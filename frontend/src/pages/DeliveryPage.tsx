import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  Truck,
  Plus,
  RefreshCw,
  UserCheck,
  Bike,
  Car,
  Navigation,
  Phone,
  AlertTriangle,
  User,
} from 'lucide-react';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Tabs } from '@/components/ui/Tabs';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import {
  deliveryService,
  DeliveryResponse,
  DeliveryStatus,
  DriverResponse,
  VehicleType,
  CreateDriverRequest,
  UpdateDeliveryStatusRequest,
} from '@/services/deliveryService';
import { toast } from 'sonner';

const STATUS_VARIANTS: Record<DeliveryStatus, 'default' | 'success' | 'warning' | 'info' | 'danger'> = {
  PENDING_ASSIGNMENT: 'warning',
  ASSIGNED: 'default',
  OUT_FOR_DELIVERY: 'info',
  DELIVERED: 'success',
  FAILED: 'danger',
};

export const DeliveryPage: React.FC = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [activeTab, setActiveTab] = useState<'DELIVERIES' | 'FLEET'>('DELIVERIES');
  const [deliveryStatusFilter, setDeliveryStatusFilter] = useState<string>('ALL');

  // Modals state
  const [assignModalDelivery, setAssignModalDelivery] = useState<DeliveryResponse | null>(null);
  const [selectedDriverId, setSelectedDriverId] = useState<number | ''>('');

  const [statusModalDelivery, setStatusModalDelivery] = useState<DeliveryResponse | null>(null);
  const [statusForm, setStatusForm] = useState<UpdateDeliveryStatusRequest>({
    status: 'OUT_FOR_DELIVERY',
    location: 'Midwest Metro Hub Gateway',
    notes: '',
    recipientName: '',
    proofOfDeliveryUrl: '',
  });

  const [isDriverModalOpen, setIsDriverModalOpen] = useState(false);
  const [driverForm, setDriverForm] = useState<CreateDriverRequest>({
    fullName: '',
    phone: '',
    licenseNumber: '',
    vehicleNumber: '',
    vehicleType: 'VAN',
    available: true,
  });

  // Queries
  const { data: deliveries = [], isLoading: isLoadingDeliveries, refetch: refetchDeliveries } = useQuery<DeliveryResponse[]>({
    queryKey: ['deliveries'],
    queryFn: () => deliveryService.getAllDeliveries(),
    staleTime: 15000,
  });

  const { data: drivers = [], isLoading: isLoadingDrivers, refetch: refetchDrivers } = useQuery<DriverResponse[]>({
    queryKey: ['drivers'],
    queryFn: () => deliveryService.getAllDrivers(),
    staleTime: 20000,
  });

  // Available drivers only for assignment dropdown
  const availableDrivers = drivers.filter((d) => d.available);

  // Mutations
  const assignDriverMutation = useMutation({
    mutationFn: ({ deliveryId, driverId }: { deliveryId: number; driverId: number }) =>
      deliveryService.assignDriver(deliveryId, driverId),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['deliveries'] });
      queryClient.invalidateQueries({ queryKey: ['drivers'] });
      toast.success('Carrier Assigned', {
        description: `Tracking ${updated.trackingNumber} assigned to driver #${updated.driverId}.`,
      });
      setAssignModalDelivery(null);
    },
    onError: (err: any) => {
      toast.error('Driver Assignment Failed', {
        description: err.response?.data?.message || 'Failed to assign driver.',
      });
    },
  });

  const updateDeliveryStatusMutation = useMutation({
    mutationFn: ({ deliveryId, req }: { deliveryId: number; req: UpdateDeliveryStatusRequest }) =>
      deliveryService.updateDeliveryStatus(deliveryId, req),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['deliveries'] });
      toast.success('Delivery Progression Updated', {
        description: `Consignment ${updated.trackingNumber} is now ${updated.status}.`,
      });
      setStatusModalDelivery(null);
    },
    onError: (err: any) => {
      toast.error('Status Update Failed', {
        description: err.response?.data?.message || 'Failed to update delivery progression.',
      });
    },
  });

  const updateDriverAvailabilityMutation = useMutation({
    mutationFn: ({ driverId, available }: { driverId: number; available: boolean }) =>
      deliveryService.updateDriverAvailability(driverId, available),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['drivers'] });
      toast.success('Driver Roster Updated', {
        description: `${updated.fullName} marked as ${updated.available ? 'AVAILABLE' : 'OFF-DUTY'}.`,
      });
    },
    onError: (err: any) => {
      toast.error('Driver Update Failed', {
        description: err.response?.data?.message || 'Failed to update driver status.',
      });
    },
  });

  const registerDriverMutation = useMutation({
    mutationFn: (req: CreateDriverRequest) => deliveryService.registerDriver(req),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['drivers'] });
      toast.success('Driver Enrolled', {
        description: `${created.fullName} enrolled with vehicle ${created.vehicleNumber}.`,
      });
      setIsDriverModalOpen(false);
      setDriverForm({ fullName: '', phone: '', licenseNumber: '', vehicleNumber: '', vehicleType: 'VAN', available: true });
    },
    onError: (err: any) => {
      toast.error('Driver Enrollment Failed', {
        description: err.response?.data?.message || 'Failed to register driver.',
      });
    },
  });

  // Filter deliveries by status
  const filteredDeliveries = deliveries.filter((d) => {
    if (deliveryStatusFilter === 'ALL') return true;
    return d.status === deliveryStatusFilter;
  });

  const handleOpenAssign = (del: DeliveryResponse) => {
    setAssignModalDelivery(del);
    setSelectedDriverId(availableDrivers[0]?.id || '');
  };

  const handleOpenStatusModal = (del: DeliveryResponse) => {
    setStatusModalDelivery(del);
    setStatusForm({
      status: del.status === 'PENDING_ASSIGNMENT' || del.status === 'ASSIGNED' ? 'OUT_FOR_DELIVERY' : 'DELIVERED',
      location: 'Regional Terminal Gate',
      notes: del.notes || '',
      recipientName: del.recipientName || '',
      proofOfDeliveryUrl: del.proofOfDeliveryUrl || '',
    });
  };

  const deliveryColumns: Column<DeliveryResponse>[] = [
    {
      key: 'trackingNumber',
      header: 'Tracking Code',
      render: (d) => (
        <span
          onClick={() => navigate(`/tracking?q=${encodeURIComponent(d.trackingNumber)}`)}
          className="font-mono font-bold text-indigo-600 hover:underline cursor-pointer flex items-center gap-1"
        >
          <Navigation className="w-3.5 h-3.5" />
          {d.trackingNumber}
        </span>
      ),
    },
    {
      key: 'orderNumber',
      header: 'Order Ref',
      render: (d) => <span className="font-mono text-slate-700">{d.orderNumber}</span>,
    },
    {
      key: 'driver',
      header: 'Assigned Driver',
      render: (d) => {
        const driver = drivers.find((drv) => drv.id === d.driverId);
        if (!driver) {
          return (
            <span className="text-amber-600 text-xs italic font-medium flex items-center gap-1">
              <AlertTriangle className="w-3 h-3" /> Unassigned
            </span>
          );
        }
        return (
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 rounded-full bg-slate-100 flex items-center justify-center text-slate-600 font-bold text-[10px]">
              {driver.fullName.charAt(0)}
            </div>
            <div>
              <span className="font-semibold text-slate-900 block leading-tight">{driver.fullName}</span>
              <span className="text-[10px] text-slate-400 font-mono">{driver.vehicleNumber}</span>
            </div>
          </div>
        );
      },
    },
    {
      key: 'status',
      header: 'Status',
      align: 'center',
      render: (d) => (
        <Badge variant={STATUS_VARIANTS[d.status]} dot>
          {d.status.replace(/_/g, ' ')}
        </Badge>
      ),
    },
    {
      key: 'timeline',
      header: 'Delivery Timestamps',
      render: (d) => (
        <div className="text-[11px] text-slate-500 font-mono space-y-0.5">
          {d.deliveredAt ? (
            <span className="text-emerald-700 font-semibold block">Delivered: {new Date(d.deliveredAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
          ) : d.assignedAt ? (
            <span>Assigned: {new Date(d.assignedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
          ) : (
            <span className="text-slate-400">Created: {new Date(d.createdAt).toLocaleDateString()}</span>
          )}
        </div>
      ),
    },
    {
      key: 'actions',
      header: 'Action',
      align: 'right',
      render: (d) => (
        <div className="flex items-center justify-end gap-1.5">
          {d.status === 'PENDING_ASSIGNMENT' ? (
            <Button
              variant="secondary"
              size="sm"
              onClick={() => handleOpenAssign(d)}
              leftIcon={<UserCheck className="w-3.5 h-3.5" />}
              className="text-xs"
            >
              Assign
            </Button>
          ) : (
            <Button
              variant="outline"
              size="sm"
              onClick={() => handleOpenStatusModal(d)}
              className="text-xs"
            >
              Update
            </Button>
          )}
        </div>
      ),
    },
  ];

  const driverColumns: Column<DriverResponse>[] = [
    {
      key: 'fullName',
      header: 'Driver Name',
      render: (dr) => (
        <div>
          <span className="font-semibold text-slate-900 block">{dr.fullName}</span>
          <span className="text-[11px] text-slate-400 font-mono">Lic: {dr.licenseNumber}</span>
        </div>
      ),
    },
    {
      key: 'phone',
      header: 'Phone Contact',
      render: (dr) => (
        <span className="text-slate-600 flex items-center gap-1 font-mono text-xs">
          <Phone className="w-3 h-3 text-slate-400" /> {dr.phone}
        </span>
      ),
    },
    {
      key: 'vehicle',
      header: 'Vehicle & Class',
      render: (dr) => {
        const vehicleIcons: Record<VehicleType, React.ReactNode> = {
          BIKE: <Bike className="w-4 h-4 text-emerald-600" />,
          VAN: <Car className="w-4 h-4 text-indigo-600" />,
          TRUCK: <Truck className="w-4 h-4 text-sky-600" />,
        };
        return (
          <div className="flex items-center gap-2">
            <div className="w-7 h-7 rounded-lg bg-slate-100 flex items-center justify-center">
              {vehicleIcons[dr.vehicleType] || <Car className="w-4 h-4 text-slate-600" />}
            </div>
            <div>
              <span className="font-mono font-bold text-xs text-slate-900 block">{dr.vehicleNumber}</span>
              <span className="text-[10px] uppercase font-semibold text-slate-400">{dr.vehicleType}</span>
            </div>
          </div>
        );
      },
    },
    {
      key: 'available',
      header: 'Availability',
      align: 'center',
      render: (dr) => (
        <button
          onClick={() =>
            updateDriverAvailabilityMutation.mutate({
              driverId: dr.id,
              available: !dr.available,
            })
          }
          className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold transition-all border ${
            dr.available
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100'
              : 'bg-slate-100 text-slate-500 border-slate-200 hover:bg-slate-200'
          }`}
          title="Click to toggle availability"
        >
          <span className={`w-2 h-2 rounded-full ${dr.available ? 'bg-emerald-500' : 'bg-slate-400'}`} />
          {dr.available ? 'AVAILABLE' : 'OFF-DUTY'}
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Delivery Operations & Carrier Fleet</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Real-time driver roster, vehicle allocations, Proof-of-Delivery verification, and transit dispatches.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => {
              refetchDeliveries();
              refetchDrivers();
            }}
            isLoading={isLoadingDeliveries || isLoadingDrivers}
            leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Sync Fleet
          </Button>
          {activeTab === 'FLEET' && (
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsDriverModalOpen(true)}
              leftIcon={<Plus className="w-3.5 h-3.5" />}
            >
              Register Driver
            </Button>
          )}
        </div>
      </div>

      {/* Main Tabs Navigation */}
      <Tabs
        tabs={[
          { id: 'DELIVERIES', label: 'Active Deliveries', count: deliveries.length },
          { id: 'FLEET', label: 'Drivers & Fleet Roster', count: drivers.length },
        ]}
        activeTab={activeTab}
        onChange={(t) => setActiveTab(t as any)}
      />

      {/* Tab 1: Active Deliveries */}
      {activeTab === 'DELIVERIES' && (
        <div className="space-y-4">
          {/* Sub-status filter bar */}
          <div className="flex items-center gap-2 overflow-x-auto pb-1">
            {['ALL', 'PENDING_ASSIGNMENT', 'ASSIGNED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED'].map((st) => (
              <button
                key={st}
                onClick={() => setDeliveryStatusFilter(st)}
                className={`px-3 py-1 rounded-lg text-xs font-semibold whitespace-nowrap transition-all border ${
                  deliveryStatusFilter === st
                    ? 'bg-indigo-600 text-white border-indigo-600 shadow-xs'
                    : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'
                }`}
              >
                {st.replace(/_/g, ' ')}
              </button>
            ))}
          </div>

          <DataTable
            columns={deliveryColumns}
            data={filteredDeliveries}
            isLoading={isLoadingDeliveries}
            emptyIcon={<Truck className="w-6 h-6 text-slate-400" />}
            emptyTitle="No deliveries match criteria"
          />
        </div>
      )}

      {/* Tab 2: Drivers & Fleet */}
      {activeTab === 'FLEET' && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Card className="border-l-4 border-l-emerald-500">
              <CardContent className="p-4">
                <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Available Drivers</span>
                <div className="text-2xl font-bold text-emerald-600 tabular-nums mt-1">
                  {drivers.filter((d) => d.available).length} Active
                </div>
                <p className="text-[11px] text-slate-400 mt-0.5">Ready for instant assignment</p>
              </CardContent>
            </Card>

            <Card className="border-l-4 border-l-slate-400">
              <CardContent className="p-4">
                <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Off-Duty / En-Route</span>
                <div className="text-2xl font-bold text-slate-700 tabular-nums mt-1">
                  {drivers.filter((d) => !d.available).length} Drivers
                </div>
                <p className="text-[11px] text-slate-400 mt-0.5">Assigned to dispatches or resting</p>
              </CardContent>
            </Card>

            <Card className="border-l-4 border-l-indigo-600">
              <CardContent className="p-4">
                <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Total Fleet Pool</span>
                <div className="text-2xl font-bold text-slate-900 tabular-nums mt-1">{drivers.length} Carriers</div>
                <p className="text-[11px] text-slate-400 mt-0.5">Bikes, vans, and freight hauliers</p>
              </CardContent>
            </Card>
          </div>

          <DataTable
            columns={driverColumns}
            data={drivers}
            isLoading={isLoadingDrivers}
            emptyIcon={<User className="w-6 h-6 text-slate-400" />}
            emptyTitle="No drivers enrolled"
          />
        </div>
      )}

      {/* Assign Driver Modal */}
      <Modal
        isOpen={!!assignModalDelivery}
        onClose={() => setAssignModalDelivery(null)}
        title={`Assign Driver to ${assignModalDelivery?.trackingNumber}`}
        description={`Allocate an available carrier to deliver Order ${assignModalDelivery?.orderNumber}.`}
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (assignModalDelivery && selectedDriverId) {
              assignDriverMutation.mutate({
                deliveryId: assignModalDelivery.id,
                driverId: Number(selectedDriverId),
              });
            }
          }}
          className="space-y-4 pt-2"
        >
          {availableDrivers.length === 0 ? (
            <div className="p-3 bg-amber-50 border border-amber-200 rounded-lg text-xs text-amber-800">
              No drivers are currently marked AVAILABLE. Switch a driver to available in the Fleet Roster or register a new one.
            </div>
          ) : (
            <Select
              label="Choose Available Carrier Driver"
              value={selectedDriverId.toString()}
              onChange={(e) => setSelectedDriverId(parseInt(e.target.value, 10))}
              options={availableDrivers.map((d) => ({
                label: `${d.fullName} (${d.vehicleNumber} - ${d.vehicleType})`,
                value: d.id.toString(),
              }))}
              required
            />
          )}

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setAssignModalDelivery(null)}>
              Cancel
            </Button>
            <Button
              variant="primary"
              type="submit"
              disabled={availableDrivers.length === 0}
              isLoading={assignDriverMutation.isPending}
            >
              Confirm Assignment
            </Button>
          </div>
        </form>
      </Modal>

      {/* Update Delivery Status Modal (with Proof of Delivery preview) */}
      <Modal
        isOpen={!!statusModalDelivery}
        onClose={() => setStatusModalDelivery(null)}
        title={`Update Delivery: ${statusModalDelivery?.trackingNumber}`}
        description="Transition carrier status, record GPS location, and capture Proof of Delivery (POD)."
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (statusModalDelivery) {
              updateDeliveryStatusMutation.mutate({
                deliveryId: statusModalDelivery.id,
                req: statusForm,
              });
            }
          }}
          className="space-y-4 pt-2"
        >
          <Select
            label="Delivery Progression Status"
            value={statusForm.status}
            onChange={(e) => setStatusForm({ ...statusForm, status: e.target.value as DeliveryStatus })}
            options={[
              { label: 'OUT_FOR_DELIVERY', value: 'OUT_FOR_DELIVERY' },
              { label: 'DELIVERED', value: 'DELIVERED' },
              { label: 'FAILED', value: 'FAILED' },
            ]}
          />

          <Input
            label="Current Checkpoint Location"
            value={statusForm.location || ''}
            onChange={(e) => setStatusForm({ ...statusForm, location: e.target.value })}
            placeholder="e.g. Recipient Doorstep / Metro Gate"
          />

          <Input
            label="Operational Notes"
            value={statusForm.notes || ''}
            onChange={(e) => setStatusForm({ ...statusForm, notes: e.target.value })}
            placeholder="e.g. Left with building reception"
          />

          {/* Conditional Proof of Delivery fields if DELIVERED */}
          {statusForm.status === 'DELIVERED' && (
            <div className="p-3 bg-indigo-50/60 border border-indigo-200 rounded-xl space-y-3">
              <span className="text-xs font-bold text-indigo-900 block">Proof of Delivery (POD)</span>
              <Input
                label="Signee / Recipient Full Name"
                placeholder="e.g. Eleanor Vance"
                value={statusForm.recipientName || ''}
                onChange={(e) => setStatusForm({ ...statusForm, recipientName: e.target.value })}
                required
              />
              <Input
                label="Proof of Delivery Image URL"
                placeholder="https://example.com/signature.png"
                value={statusForm.proofOfDeliveryUrl || ''}
                onChange={(e) => setStatusForm({ ...statusForm, proofOfDeliveryUrl: e.target.value })}
              />

              {statusForm.proofOfDeliveryUrl && (
                <div className="mt-2 text-xs">
                  <span className="text-slate-500 block mb-1">Live Image Preview:</span>
                  <img
                    src={statusForm.proofOfDeliveryUrl}
                    alt="Proof of Delivery Preview"
                    className="w-full h-32 object-cover rounded-lg border border-slate-300"
                    onError={(e) => {
                      (e.target as any).style.display = 'none';
                    }}
                  />
                </div>
              )}
            </div>
          )}

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setStatusModalDelivery(null)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={updateDeliveryStatusMutation.isPending}>
              Save Status
            </Button>
          </div>
        </form>
      </Modal>

      {/* Register Driver Modal */}
      <Modal
        isOpen={isDriverModalOpen}
        onClose={() => setIsDriverModalOpen(false)}
        title="Enroll Driver into Fleet Pool"
        description="Register carrier operator credentials and vehicle specs."
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            registerDriverMutation.mutate(driverForm);
          }}
          className="space-y-4 pt-2"
        >
          <Input
            label="Full Name"
            placeholder="e.g. Dave Miller"
            value={driverForm.fullName}
            onChange={(e) => setDriverForm({ ...driverForm, fullName: e.target.value })}
            required
          />
          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Phone Number"
              placeholder="+1 (555) 000-0000"
              value={driverForm.phone}
              onChange={(e) => setDriverForm({ ...driverForm, phone: e.target.value })}
              required
            />
            <Input
              label="Driver License #"
              placeholder="DL-IL-99021"
              value={driverForm.licenseNumber}
              onChange={(e) => setDriverForm({ ...driverForm, licenseNumber: e.target.value })}
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Vehicle Registration Plate"
              placeholder="IL-TRK-7740"
              value={driverForm.vehicleNumber}
              onChange={(e) => setDriverForm({ ...driverForm, vehicleNumber: e.target.value })}
              required
            />
            <Select
              label="Vehicle Class"
              value={driverForm.vehicleType}
              onChange={(e) => setDriverForm({ ...driverForm, vehicleType: e.target.value as VehicleType })}
              options={[
                { label: 'VAN', value: 'VAN' },
                { label: 'TRUCK', value: 'TRUCK' },
                { label: 'BIKE', value: 'BIKE' },
              ]}
            />
          </div>

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsDriverModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={registerDriverMutation.isPending}>
              Enroll Driver
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
