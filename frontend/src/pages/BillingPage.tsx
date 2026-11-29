import React, { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  CreditCard,
  Plus,
  RefreshCw,
  Calculator,
  Receipt,
  Banknote,
  Scale,
} from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Tabs } from '@/components/ui/Tabs';
import { SlideOverDrawer } from '@/components/ui/SlideOverDrawer';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import {
  billingService,
  InvoiceResponse,
  InvoiceStatus,
  PaymentMethod,
  ShippingCalculationRequest,
  ShippingCalculationResponse,
  PayInvoiceRequest,
  CodReconcileRequest,
  CreateInvoiceRequest,
} from '@/services/billingService';
import { deliveryService, DriverResponse } from '@/services/deliveryService';
import { toast } from 'sonner';

const STATUS_VARIANTS: Record<InvoiceStatus, 'default' | 'success' | 'warning' | 'info' | 'danger'> = {
  PENDING: 'warning',
  PAID: 'success',
  OVERDUE: 'danger',
  CANCELLED: 'default',
  REFUNDED: 'info',
};

export const BillingPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const [activeMainTab, setActiveMainTab] = useState<'INVOICES' | 'CALCULATOR'>('INVOICES');
  const [invoiceStatusFilter, setInvoiceStatusFilter] = useState<string>('ALL');
  const [search, setSearch] = useState<string>(searchParams.get('search') || '');

  // Slide-over invoice details
  const [selectedInvoice, setSelectedInvoice] = useState<InvoiceResponse | null>(null);

  // Modals state
  const [isPayModalOpen, setIsPayModalOpen] = useState(false);
  const [isCodModalOpen, setIsCodModalOpen] = useState(false);
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);

  // Pay Form
  const [payForm, setPayForm] = useState<PayInvoiceRequest>({
    paymentMethod: 'CARD',
    transactionReference: `TXN-REF-${Math.floor(10000 + Math.random() * 90000)}`,
    amount: 0,
  });

  // COD Reconcile Form
  const [codForm, setCodForm] = useState<CodReconcileRequest>({
    driverId: 1,
    amount: 0,
    notes: 'Cash collected upon delivery drop',
  });

  // Manual Invoice Form
  const [createForm, setCreateForm] = useState<CreateInvoiceRequest>({
    orderId: 105,
    orderNumber: 'ORD-2026-10043',
    customerId: 1,
    subtotal: 1200.0,
    shippingFee: 45.0,
    taxAmount: 96.0,
    paymentMethod: 'CARD',
  });

  // Shipping Calculator State
  const [calcForm, setCalcForm] = useState<ShippingCalculationRequest>({
    weightKg: 5.5,
    distanceKm: 120.0,
    lengthCm: 40.0,
    widthCm: 30.0,
    heightCm: 25.0,
    serviceType: 'STANDARD',
  });
  const [calcQuote, setCalcQuote] = useState<ShippingCalculationResponse | null>(null);
  const [isCalculatingQuote, setIsCalculatingQuote] = useState(false);

  // Query Invoices
  const { data: invoices = [], isLoading: isLoadingInvoices, refetch: refetchInvoices } = useQuery<InvoiceResponse[]>({
    queryKey: ['invoices'],
    queryFn: () => billingService.getAllInvoices(),
    staleTime: 15000,
  });

  // Query Drivers for COD Reconciliation Picker
  const { data: drivers = [] } = useQuery<DriverResponse[]>({
    queryKey: ['drivers'],
    queryFn: async () => {
      try {
        return await deliveryService.getAllDrivers();
      } catch {
        return [];
      }
    },
    staleTime: 30000,
  });

  // Mutations
  const payInvoiceMutation = useMutation({
    mutationFn: ({ invoiceId, req }: { invoiceId: number; req: PayInvoiceRequest }) =>
      billingService.payInvoice(invoiceId, req),
    onSuccess: (updated, variables) => {
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      setSelectedInvoice(updated);
      toast.success('Payment Recorded', {
        description: `Settled $${variables.req.amount.toFixed(2)} via ${variables.req.paymentMethod}.`,
      });
      setIsPayModalOpen(false);
    },
    onError: (err: any) => {
      toast.error('Payment Failed', {
        description: err.response?.data?.message || 'Unable to process invoice payment.',
      });
    },
  });

  const reconcileCodMutation = useMutation({
    mutationFn: ({ invoiceId, req }: { invoiceId: number; req: CodReconcileRequest }) =>
      billingService.reconcileCod(invoiceId, req),
    onSuccess: (updated, variables) => {
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      setSelectedInvoice(updated);
      toast.success('COD Cash Reconciled', {
        description: `Reconciled with driver #${variables.req.driverId}.`,
      });
      setIsCodModalOpen(false);
    },
    onError: (err: any) => {
      toast.error('COD Reconciliation Failed', {
        description: err.response?.data?.message || 'Unable to reconcile COD payment.',
      });
    },
  });

  const createInvoiceMutation = useMutation({
    mutationFn: (req: CreateInvoiceRequest) => billingService.createInvoice(req),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      toast.success('Invoice Created', {
        description: `Invoice ${created.invoiceNumber} billed to customer #${created.customerId}.`,
      });
      setIsCreateModalOpen(false);
    },
    onError: (err: any) => {
      toast.error('Invoice Creation Failed', {
        description: err.response?.data?.message || 'Unable to create invoice on backend.',
      });
    },
  });

  // Calculate Shipping Rate
  const handleCalculateShipping = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsCalculatingQuote(true);
    try {
      const quote = await billingService.calculateShipping(calcForm);
      setCalcQuote(quote);
      toast.success('Shipping Quote Calculated', {
        description: `Chargeable weight: ${quote.chargeableWeightKg} kg, Total: $${quote.totalShippingFee.toFixed(2)}`,
      });
    } catch (err: any) {
      toast.error('Quote Calculation Failed', {
        description: err.response?.data?.message || 'Unable to calculate freight quote from backend.',
      });
    } finally {
      setIsCalculatingQuote(false);
    }
  };

  // KPI calculations
  const totalBilled = invoices.reduce((sum, inv) => sum + (Number(inv.totalAmount) || 0), 0);
  const totalCollected = invoices
    .filter((inv) => inv.status === 'PAID')
    .reduce((sum, inv) => sum + (Number(inv.totalAmount) || 0), 0);
  const pendingReceivables = invoices
    .filter((inv) => inv.status === 'PENDING' || inv.status === 'OVERDUE')
    .reduce((sum, inv) => sum + (Number(inv.totalAmount) || 0), 0);

  // Filter invoices
  const filteredInvoices = invoices.filter((inv) => {
    const matchesSearch =
      inv.invoiceNumber.toLowerCase().includes(search.toLowerCase()) ||
      inv.orderNumber.toLowerCase().includes(search.toLowerCase()) ||
      `cust-00${inv.customerId}`.toLowerCase().includes(search.toLowerCase());

    if (!matchesSearch) return false;
    if (invoiceStatusFilter === 'ALL') return true;
    return inv.status === invoiceStatusFilter;
  });

  const invoiceColumns: Column<InvoiceResponse>[] = [
    {
      key: 'invoiceNumber',
      header: 'Invoice Code',
      render: (inv) => <span className="font-mono font-bold text-indigo-600">{inv.invoiceNumber}</span>,
    },
    {
      key: 'orderNumber',
      header: 'Order Reference',
      render: (inv) => <span className="font-mono text-slate-700">{inv.orderNumber}</span>,
    },
    {
      key: 'customerId',
      header: 'Customer ID',
      render: (inv) => <span className="font-mono text-slate-600">CUST-00{inv.customerId}</span>,
    },
    {
      key: 'paymentMethod',
      header: 'Payment Terms',
      render: (inv) => (
        <span className="text-xs font-medium text-slate-700 bg-slate-100 px-2 py-0.5 rounded">
          {inv.paymentMethod}
        </span>
      ),
    },
    {
      key: 'totalAmount',
      header: 'Total Value',
      align: 'right',
      render: (inv) => (
        <span className="tabular-nums font-bold text-slate-900">
          ${Number(inv.totalAmount).toFixed(2)}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      align: 'center',
      render: (inv) => (
        <Badge variant={STATUS_VARIANTS[inv.status]} dot>
          {inv.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Action',
      align: 'right',
      render: (inv) => (
        <Button
          variant="secondary"
          size="sm"
          onClick={() => setSelectedInvoice(inv)}
          className="text-xs"
        >
          Breakdown
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Billing, Settlement & Freight Calculator</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Accounts receivable, payment transactions, cash-on-delivery reconciliation, and volumetric rate calculator.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => refetchInvoices()}
            isLoading={isLoadingInvoices}
            leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Sync Invoices
          </Button>
          {activeMainTab === 'INVOICES' && (
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsCreateModalOpen(true)}
              leftIcon={<Plus className="w-3.5 h-3.5" />}
            >
              Manual Invoice
            </Button>
          )}
        </div>
      </div>

      {/* Main Tabs Navigation */}
      <Tabs
        tabs={[
          { id: 'INVOICES', label: 'Invoices & Payments', count: invoices.length },
          { id: 'CALCULATOR', label: 'Shipping Rate Calculator' },
        ]}
        activeTab={activeMainTab}
        onChange={(t) => setActiveMainTab(t as any)}
      />

      {/* Tab 1: Invoices & Payments */}
      {activeMainTab === 'INVOICES' && (
        <div className="space-y-6">
          {/* KPI Strip */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Card className="border-l-4 border-l-slate-400">
              <CardContent className="p-4">
                <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Total Billed</span>
                <div className="text-2xl font-bold text-slate-900 tabular-nums mt-1">
                  ${totalBilled.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </div>
                <p className="text-[11px] text-slate-400 mt-0.5">Across all issued consignment invoices</p>
              </CardContent>
            </Card>

            <Card className="border-l-4 border-l-emerald-500">
              <CardContent className="p-4">
                <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Collected (PAID)</span>
                <div className="text-2xl font-bold text-emerald-600 tabular-nums mt-1">
                  ${totalCollected.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </div>
                <p className="text-[11px] text-slate-400 mt-0.5">Settled via Card, ACH, and COD</p>
              </CardContent>
            </Card>

            <Card className="border-l-4 border-l-amber-500">
              <CardContent className="p-4">
                <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Pending Receivables</span>
                <div className="text-2xl font-bold text-amber-600 tabular-nums mt-1">
                  ${pendingReceivables.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </div>
                <p className="text-[11px] text-slate-400 mt-0.5">Unsettled or overdue carrier balances</p>
              </CardContent>
            </Card>
          </div>

          {/* Sub-status filter bar */}
          <div className="flex items-center gap-2 overflow-x-auto pb-1">
            {['ALL', 'PENDING', 'PAID', 'OVERDUE', 'CANCELLED', 'REFUNDED'].map((st) => (
              <button
                key={st}
                onClick={() => setInvoiceStatusFilter(st)}
                className={`px-3 py-1 rounded-lg text-xs font-semibold whitespace-nowrap transition-all border ${
                  invoiceStatusFilter === st
                    ? 'bg-indigo-600 text-white border-indigo-600 shadow-xs'
                    : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'
                }`}
              >
                {st}
              </button>
            ))}
          </div>

          <DataTable
            columns={invoiceColumns}
            data={filteredInvoices}
            isLoading={isLoadingInvoices}
            searchValue={search}
            onSearchChange={setSearch}
            searchPlaceholder="Search invoices by invoice #, order reference, or customer ID..."
            emptyIcon={<Receipt className="w-6 h-6 text-slate-400" />}
            emptyTitle="No invoices found"
          />
        </div>
      )}

      {/* Tab 2: Shipping Rate Calculator */}
      {activeMainTab === 'CALCULATOR' && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
          {/* Calculator Input Form */}
          <Card>
            <CardHeader>
              <CardTitle>Volumetric Freight Calculator</CardTitle>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleCalculateShipping} className="space-y-4">
                <div className="grid grid-cols-2 gap-3">
                  <Input
                    label="Actual Tare Weight (kg)"
                    type="number"
                    step="0.1"
                    min="0.1"
                    value={calcForm.weightKg}
                    onChange={(e) => setCalcForm({ ...calcForm, weightKg: parseFloat(e.target.value) || 0.1 })}
                    required
                  />
                  <Input
                    label="Delivery Haul Distance (km)"
                    type="number"
                    step="1"
                    min="1"
                    value={calcForm.distanceKm}
                    onChange={(e) => setCalcForm({ ...calcForm, distanceKm: parseFloat(e.target.value) || 1 })}
                    required
                  />
                </div>

                <div className="space-y-1.5">
                  <label className="block text-xs font-semibold text-slate-700">
                    Package Dimensions (cm) - Volumetric Factor (L x W x H / 5000)
                  </label>
                  <div className="grid grid-cols-3 gap-2">
                    <Input
                      placeholder="Length (cm)"
                      type="number"
                      value={calcForm.lengthCm || ''}
                      onChange={(e) => setCalcForm({ ...calcForm, lengthCm: parseFloat(e.target.value) || 0 })}
                    />
                    <Input
                      placeholder="Width (cm)"
                      type="number"
                      value={calcForm.widthCm || ''}
                      onChange={(e) => setCalcForm({ ...calcForm, widthCm: parseFloat(e.target.value) || 0 })}
                    />
                    <Input
                      placeholder="Height (cm)"
                      type="number"
                      value={calcForm.heightCm || ''}
                      onChange={(e) => setCalcForm({ ...calcForm, heightCm: parseFloat(e.target.value) || 0 })}
                    />
                  </div>
                </div>

                <div className="space-y-1.5">
                  <label className="block text-xs font-semibold text-slate-700">Delivery Service Level</label>
                  <div className="grid grid-cols-2 gap-3">
                    <button
                      type="button"
                      onClick={() => setCalcForm({ ...calcForm, serviceType: 'STANDARD' })}
                      className={`p-3 rounded-xl border text-left transition-all ${
                        calcForm.serviceType === 'STANDARD'
                          ? 'border-indigo-600 bg-indigo-50/50 text-indigo-950 font-semibold'
                          : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                      }`}
                    >
                      <div className="text-xs">Standard Freight</div>
                      <div className="text-[11px] text-slate-500 font-normal">2-4 business days SLA</div>
                    </button>

                    <button
                      type="button"
                      onClick={() => setCalcForm({ ...calcForm, serviceType: 'EXPRESS' })}
                      className={`p-3 rounded-xl border text-left transition-all ${
                        calcForm.serviceType === 'EXPRESS'
                          ? 'border-indigo-600 bg-indigo-50/50 text-indigo-950 font-semibold'
                          : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                      }`}
                    >
                      <div className="text-xs">Express Carrier</div>
                      <div className="text-[11px] text-slate-500 font-normal">Next-day guaranteed delivery</div>
                    </button>
                  </div>
                </div>

                <Button
                  variant="primary"
                  type="submit"
                  isLoading={isCalculatingQuote}
                  leftIcon={<Calculator className="w-4 h-4" />}
                  className="w-full"
                >
                  Generate Live Freight Quote
                </Button>
              </form>
            </CardContent>
          </Card>

          {/* Quote Card Display */}
          <Card className="border-t-4 border-t-emerald-500">
            <CardHeader>
              <CardTitle>Calculated Freight Quote</CardTitle>
            </CardHeader>
            <CardContent>
              {calcQuote ? (
                <div className="space-y-4 text-xs">
                  <div className="bg-emerald-50/60 p-4 rounded-xl border border-emerald-200/80 flex items-center justify-between">
                    <div>
                      <span className="text-[11px] text-emerald-800 uppercase font-bold block">
                        Total Chargeable Freight
                      </span>
                      <span className="text-2xl font-bold text-emerald-700 tabular-nums">
                        ${calcQuote.totalShippingFee.toFixed(2)} USD
                      </span>
                    </div>
                    <Badge variant="success" size="md">
                      {calcQuote.serviceType}
                    </Badge>
                  </div>

                  <div className="space-y-2 border-t border-slate-100 pt-3 text-slate-700">
                    <div className="flex justify-between">
                      <span className="text-slate-500">Actual Tare Weight:</span>
                      <span className="font-semibold tabular-nums">{calcQuote.actualWeightKg} kg</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-500">Volumetric Weight:</span>
                      <span className="font-semibold tabular-nums">{calcQuote.volumetricWeightKg} kg</span>
                    </div>
                    <div className="flex justify-between border-t border-slate-100 pt-1">
                      <span className="text-slate-500 font-semibold">Billed Chargeable Weight:</span>
                      <span className="font-bold text-indigo-700 tabular-nums">{calcQuote.chargeableWeightKg} kg</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-500">Base Freight Allocation:</span>
                      <span className="tabular-nums">${Number(calcQuote.baseFee).toFixed(2)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-500">Distance Surcharge:</span>
                      <span className="tabular-nums">${Number(calcQuote.distanceFee).toFixed(2)}</span>
                    </div>
                    {calcQuote.serviceFee > 0 && (
                      <div className="flex justify-between">
                        <span className="text-slate-500">Express Priority Service Fee:</span>
                        <span className="tabular-nums text-indigo-600 font-semibold">+${Number(calcQuote.serviceFee).toFixed(2)}</span>
                      </div>
                    )}
                  </div>
                </div>
              ) : (
                <div className="py-16 text-center text-xs text-slate-400 flex flex-col items-center justify-center">
                  <Scale className="w-8 h-8 text-slate-300 mb-2" />
                  <span>Configure package parameters on the left to compute live freight charges.</span>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      {/* Slide-over Invoice Breakdown Drawer */}
      <SlideOverDrawer
        isOpen={!!selectedInvoice}
        onClose={() => setSelectedInvoice(null)}
        title={selectedInvoice ? `Invoice: ${selectedInvoice.invoiceNumber}` : ''}
        description={selectedInvoice ? `Order Reference: ${selectedInvoice.orderNumber}` : ''}
        size="lg"
      >
        {selectedInvoice && (
          <div className="space-y-6 text-xs text-slate-800">
            {/* Top Status & Total */}
            <div className="bg-slate-50 p-4 rounded-xl border border-slate-200/80 space-y-3">
              <div className="flex justify-between items-center">
                <span className="font-semibold text-slate-500 uppercase">Settlement Status</span>
                <Badge variant={STATUS_VARIANTS[selectedInvoice.status]} size="md" dot>
                  {selectedInvoice.status}
                </Badge>
              </div>

              <div className="border-t border-slate-200 pt-2 flex justify-between items-center">
                <span className="font-bold text-slate-700">Total Billed:</span>
                <span className="text-xl font-bold text-indigo-700 tabular-nums">
                  ${Number(selectedInvoice.totalAmount).toFixed(2)} USD
                </span>
              </div>
            </div>

            {/* Itemized Financial Breakdown */}
            <div className="space-y-2 p-4 bg-white rounded-xl border border-slate-200">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">Itemized Breakdown</h4>
              <div className="flex justify-between">
                <span className="text-slate-500">Consignment Subtotal:</span>
                <span className="font-medium tabular-nums">${Number(selectedInvoice.subtotal).toFixed(2)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Freight & Shipping Fee:</span>
                <span className="font-medium tabular-nums">${Number(selectedInvoice.shippingFee).toFixed(2)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Estimated VAT / Tax (8%):</span>
                <span className="font-medium tabular-nums">${Number(selectedInvoice.taxAmount).toFixed(2)}</span>
              </div>
              <div className="flex justify-between border-t border-slate-200 pt-2 font-bold text-slate-900">
                <span>Grand Total:</span>
                <span className="tabular-nums">${Number(selectedInvoice.totalAmount).toFixed(2)}</span>
              </div>
            </div>

            {/* Actions for PENDING / OVERDUE Invoices */}
            {(selectedInvoice.status === 'PENDING' || selectedInvoice.status === 'OVERDUE') && (
              <div className="p-4 bg-amber-50/60 border border-amber-200 rounded-xl space-y-3">
                <h4 className="text-xs font-bold text-amber-900">Settlement Actions</h4>
                <div className="grid grid-cols-2 gap-2">
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={() => {
                      setPayForm({
                        paymentMethod: 'CARD',
                        transactionReference: `TXN-REF-${Math.floor(10000 + Math.random() * 90000)}`,
                        amount: selectedInvoice.totalAmount,
                      });
                      setIsPayModalOpen(true);
                    }}
                    leftIcon={<CreditCard className="w-3.5 h-3.5" />}
                  >
                    Record Payment
                  </Button>

                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => {
                      setCodForm({
                        driverId: drivers[0]?.id || 1,
                        amount: selectedInvoice.totalAmount,
                        notes: `Cash collected for ${selectedInvoice.orderNumber}`,
                      });
                      setIsCodModalOpen(true);
                    }}
                    leftIcon={<Banknote className="w-3.5 h-3.5" />}
                  >
                    COD Reconcile
                  </Button>
                </div>
              </div>
            )}

            {/* Payment Transactions History */}
            <div className="space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500">Transaction History</h4>
              {selectedInvoice.transactions && selectedInvoice.transactions.length > 0 ? (
                selectedInvoice.transactions.map((txn) => (
                  <div key={txn.id} className="p-3 bg-slate-50 rounded-lg border border-slate-200 text-xs flex justify-between">
                    <div>
                      <span className="font-mono font-bold text-slate-900 block">{txn.transactionReference}</span>
                      <span className="text-[10px] text-slate-400">{txn.paymentMethod} &bull; {new Date(txn.createdAt).toLocaleDateString()}</span>
                    </div>
                    <div className="text-right">
                      <span className="font-bold text-emerald-600 tabular-nums block">${Number(txn.amount).toFixed(2)}</span>
                      <span className="text-[10px] text-slate-500 font-semibold">{txn.status}</span>
                    </div>
                  </div>
                ))
              ) : (
                <div className="p-3 text-slate-400 italic">No transactions recorded yet for this invoice.</div>
              )}
            </div>
          </div>
        )}
      </SlideOverDrawer>

      {/* Record Payment Modal */}
      <Modal
        isOpen={isPayModalOpen}
        onClose={() => setIsPayModalOpen(false)}
        title="Record Payment Settlement"
        description={`Record incoming settlement for Invoice ${selectedInvoice?.invoiceNumber}.`}
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (selectedInvoice) {
              payInvoiceMutation.mutate({ invoiceId: selectedInvoice.id, req: payForm });
            }
          }}
          className="space-y-4 pt-2"
        >
          <Select
            label="Payment Gateway / Method"
            value={payForm.paymentMethod}
            onChange={(e) => setPayForm({ ...payForm, paymentMethod: e.target.value as PaymentMethod })}
            options={[
              { label: 'Credit Card (Stripe Gateway)', value: 'CARD' },
              { label: 'ACH / Corporate Bank Wire', value: 'BANK_TRANSFER' },
            ]}
          />

          <Input
            label="Transaction Reference Code"
            value={payForm.transactionReference || ''}
            onChange={(e) => setPayForm({ ...payForm, transactionReference: e.target.value })}
            required
          />

          <Input
            label="Settlement Amount ($ USD)"
            type="number"
            step="0.01"
            value={payForm.amount}
            onChange={(e) => setPayForm({ ...payForm, amount: parseFloat(e.target.value) || 0 })}
            required
          />

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsPayModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={payInvoiceMutation.isPending}>
              Confirm Settlement
            </Button>
          </div>
        </form>
      </Modal>

      {/* COD Driver Reconcile Modal */}
      <Modal
        isOpen={isCodModalOpen}
        onClose={() => setIsCodModalOpen(false)}
        title="Reconcile Cash-On-Delivery (COD)"
        description={`Reconcile physical cash handed over by delivery driver for ${selectedInvoice?.invoiceNumber}.`}
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (selectedInvoice) {
              reconcileCodMutation.mutate({ invoiceId: selectedInvoice.id, req: codForm });
            }
          }}
          className="space-y-4 pt-2"
        >
          <Select
            label="Collecting Fleet Driver"
            value={codForm.driverId.toString()}
            onChange={(e) => setCodForm({ ...codForm, driverId: parseInt(e.target.value, 10) || 1 })}
            options={drivers.map((d) => ({
              label: `${d.fullName} (${d.vehicleNumber})`,
              value: d.id.toString(),
            }))}
            required
          />

          <Input
            label="Reconciled Cash Amount ($ USD)"
            type="number"
            step="0.01"
            value={codForm.amount}
            onChange={(e) => setCodForm({ ...codForm, amount: parseFloat(e.target.value) || 0 })}
            required
          />

          <Input
            label="Discrepancy / Audit Notes"
            value={codForm.notes || ''}
            onChange={(e) => setCodForm({ ...codForm, notes: e.target.value })}
          />

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsCodModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={reconcileCodMutation.isPending}>
              Reconcile Cash
            </Button>
          </div>
        </form>
      </Modal>

      {/* Create Manual Invoice Modal */}
      <Modal
        isOpen={isCreateModalOpen}
        onClose={() => setIsCreateModalOpen(false)}
        title="Generate Outbound Consignment Invoice"
        description="Issue an accounts-receivable invoice for order billing."
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            createInvoiceMutation.mutate(createForm);
          }}
          className="space-y-4 pt-2"
        >
          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Order Reference Number"
              placeholder="e.g. ORD-2026-10043"
              value={createForm.orderNumber}
              onChange={(e) => setCreateForm({ ...createForm, orderNumber: e.target.value })}
              required
            />
            <Input
              label="Order ID"
              type="number"
              value={createForm.orderId}
              onChange={(e) => setCreateForm({ ...createForm, orderId: parseInt(e.target.value, 10) || 1 })}
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Customer ID"
              type="number"
              value={createForm.customerId}
              onChange={(e) => setCreateForm({ ...createForm, customerId: parseInt(e.target.value, 10) || 1 })}
              required
            />
            <Select
              label="Payment Terms"
              value={createForm.paymentMethod || 'CARD'}
              onChange={(e) => setCreateForm({ ...createForm, paymentMethod: e.target.value as PaymentMethod })}
              options={[
                { label: 'Credit Card', value: 'CARD' },
                { label: 'Bank Wire / ACH', value: 'BANK_TRANSFER' },
                { label: 'Cash on Delivery (COD)', value: 'COD' },
              ]}
            />
          </div>

          <div className="grid grid-cols-3 gap-2">
            <Input
              label="Subtotal ($)"
              type="number"
              step="0.01"
              value={createForm.subtotal}
              onChange={(e) => setCreateForm({ ...createForm, subtotal: parseFloat(e.target.value) || 0 })}
              required
            />
            <Input
              label="Shipping Fee ($)"
              type="number"
              step="0.01"
              value={createForm.shippingFee}
              onChange={(e) => setCreateForm({ ...createForm, shippingFee: parseFloat(e.target.value) || 0 })}
              required
            />
            <Input
              label="Tax Amount ($)"
              type="number"
              step="0.01"
              value={createForm.taxAmount || 0}
              onChange={(e) => setCreateForm({ ...createForm, taxAmount: parseFloat(e.target.value) || 0 })}
            />
          </div>

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsCreateModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={createInvoiceMutation.isPending}>
              Issue Invoice
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
