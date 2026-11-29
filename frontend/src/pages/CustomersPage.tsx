import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  Users,
  Plus,
  Mail,
  Phone,
  Building2,
  MapPin,
  RefreshCw,
  ExternalLink,
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Modal } from '@/components/ui/Modal';
import { SlideOverDrawer } from '@/components/ui/SlideOverDrawer';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { customerService, Customer, Address, CreateCustomerRequest } from '@/services/customerService';
import { toast } from 'sonner';

export const CustomersPage: React.FC = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [selectedCustomer, setSelectedCustomer] = useState<Customer | null>(null);

  // New Customer Form with optional initial address
  const [createForm, setCreateForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    companyName: '',
    includeAddress: true,
    label: 'OFFICE',
    street: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'USA',
  });

  // Edit Profile Form state (inside drawer)
  const [editForm, setEditForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    companyName: '',
    active: true,
  });

  // New Address Form state (inside drawer)
  const [addressForm, setAddressForm] = useState({
    label: 'WAREHOUSE',
    street: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'USA',
    isDefault: false,
  });

  // Query Customers from live database
  const { data: customers = [], isLoading, isRefetching, refetch } = useQuery<Customer[]>({
    queryKey: ['customers'],
    queryFn: () => customerService.getAll(),
    staleTime: 30000,
  });

  // Create Customer Mutation
  const createMutation = useMutation({
    mutationFn: (req: CreateCustomerRequest) => customerService.create(req),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['customers'] });
      toast.success('Customer Registered', {
        description: `Account for ${created.companyName || `${created.firstName} ${created.lastName}`} created.`,
      });
      setIsCreateModalOpen(false);
      resetCreateForm();
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to register customer in database.';
      toast.error('Registration Failed', { description: msg });
    },
  });

  // Update Customer Mutation
  const updateMutation = useMutation({
    mutationFn: ({ id, data }: { id: number; data: any }) => customerService.update(id, data),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['customers'] });
      setSelectedCustomer(updated);
      toast.success('Profile Updated', { description: 'Customer details saved successfully.' });
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to update customer in database.';
      toast.error('Update Failed', { description: msg });
    },
  });

  // Add Address Mutation
  const addAddressMutation = useMutation({
    mutationFn: ({ customerId, address }: { customerId: number; address: Omit<Address, 'id'> }) =>
      customerService.addAddress(customerId, address),
    onSuccess: (newAddr) => {
      queryClient.invalidateQueries({ queryKey: ['customers'] });
      if (selectedCustomer) {
        const updatedAddresses = [...(selectedCustomer.addresses || []), newAddr];
        setSelectedCustomer({ ...selectedCustomer, addresses: updatedAddresses });
      }
      toast.success('Address Added', { description: 'New delivery destination registered.' });
      setAddressForm({ label: 'WAREHOUSE', street: '', city: '', state: '', postalCode: '', country: 'USA', isDefault: false });
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to add address in database.';
      toast.error('Address Creation Failed', { description: msg });
    },
  });

  const resetCreateForm = () => {
    setCreateForm({
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      companyName: '',
      includeAddress: true,
      label: 'OFFICE',
      street: '',
      city: '',
      state: '',
      postalCode: '',
      country: 'USA',
    });
  };

  const handleOpenDrawer = (cust: Customer) => {
    setSelectedCustomer(cust);
    setEditForm({
      firstName: cust.firstName,
      lastName: cust.lastName,
      email: cust.email,
      phone: cust.phone || '',
      companyName: cust.companyName || '',
      active: cust.active,
    });
  };

  const handleCreateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!createForm.firstName || !createForm.lastName || !createForm.email) {
      toast.error('Validation Error', { description: 'First name, last name, and email are required.' });
      return;
    }

    const payload: CreateCustomerRequest = {
      firstName: createForm.firstName.trim(),
      lastName: createForm.lastName.trim(),
      email: createForm.email.trim(),
      phone: createForm.phone.trim(),
      companyName: createForm.companyName.trim(),
      initialAddress:
        createForm.includeAddress && createForm.street && createForm.city && createForm.postalCode
          ? {
              label: createForm.label,
              street: createForm.street.trim(),
              city: createForm.city.trim(),
              state: createForm.state.trim(),
              postalCode: createForm.postalCode.trim(),
              country: createForm.country.trim(),
              isDefault: true,
            }
          : undefined,
    };

    createMutation.mutate(payload);
  };

  const handleEditSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCustomer) return;
    updateMutation.mutate({
      id: selectedCustomer.id,
      data: editForm,
    });
  };

  const handleAddAddressSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCustomer || !addressForm.street || !addressForm.city || !addressForm.postalCode) {
      toast.error('Validation Error', { description: 'Street, city, and postal code are mandatory.' });
      return;
    }
    addAddressMutation.mutate({
      customerId: selectedCustomer.id,
      address: addressForm,
    });
  };

  const filteredCustomers = customers.filter(
    (c) =>
      `${c.firstName} ${c.lastName}`.toLowerCase().includes(search.toLowerCase()) ||
      (c.companyName && c.companyName.toLowerCase().includes(search.toLowerCase())) ||
      c.email.toLowerCase().includes(search.toLowerCase()) ||
      (c.phone && c.phone.includes(search))
  );

  const columns: Column<Customer>[] = [
    {
      key: 'name',
      header: 'Customer Contact',
      render: (c) => (
        <div>
          <span className="font-semibold text-slate-900 block">
            {c.firstName} {c.lastName}
          </span>
          <span className="text-[11px] text-slate-400 font-mono">CUST-00{c.id}</span>
        </div>
      ),
    },
    {
      key: 'companyName',
      header: 'Company / Organization',
      render: (c) => (
        <div className="flex items-center gap-1.5 font-medium text-slate-800">
          <Building2 className="w-3.5 h-3.5 text-slate-400" />
          <span>{c.companyName || 'Individual Account'}</span>
        </div>
      ),
    },
    {
      key: 'contact',
      header: 'Email & Phone',
      render: (c) => (
        <div className="space-y-0.5 text-slate-600">
          <div className="flex items-center gap-1 text-[11px]">
            <Mail className="w-3 h-3 text-slate-400" />
            <span>{c.email}</span>
          </div>
          {c.phone && (
            <div className="flex items-center gap-1 text-[11px] text-slate-400">
              <Phone className="w-3 h-3" />
              <span>{c.phone}</span>
            </div>
          )}
        </div>
      ),
    },
    {
      key: 'addressCount',
      header: 'Saved Addresses',
      align: 'center',
      render: (c) => (
        <span className="inline-flex items-center gap-1 font-medium text-slate-700 bg-slate-100 px-2 py-0.5 rounded text-xs">
          <MapPin className="w-3 h-3 text-indigo-500" />
          <span>{c.addresses?.length || 0} locations</span>
        </span>
      ),
    },
    {
      key: 'active',
      header: 'Status',
      align: 'center',
      render: (c) => (
        <Badge variant={c.active ? 'success' : 'slate'} dot>
          {c.active ? 'ACTIVE' : 'INACTIVE'}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Profile',
      align: 'right',
      render: (c) => (
        <Button
          variant="secondary"
          size="sm"
          onClick={() => handleOpenDrawer(c)}
          className="text-xs"
        >
          View Profile
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner & Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Customer Accounts & Logistics Directory</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Manage shipper accounts, delivery destination addresses, credit terms, and order history.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => refetch()}
            isLoading={isLoading || isRefetching}
            leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Sync Directory
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => {
              resetCreateForm();
              setIsCreateModalOpen(true);
            }}
            leftIcon={<Plus className="w-3.5 h-3.5" />}
          >
            New Customer
          </Button>
        </div>
      </div>

      {/* Main Customers Table */}
      <DataTable
        columns={columns}
        data={filteredCustomers}
        isLoading={isLoading}
        searchValue={search}
        onSearchChange={setSearch}
        searchPlaceholder="Filter customers by name, company, email, or phone..."
        emptyIcon={<Users className="w-6 h-6 text-slate-400" />}
        emptyTitle="No customer profiles match criteria"
        emptyMessage="Click 'New Customer' to register a logistics partner and configure delivery destinations."
      />

      {/* New Customer Modal */}
      <Modal
        isOpen={isCreateModalOpen}
        onClose={() => setIsCreateModalOpen(false)}
        title="Register Logistics Client Account"
        description="Establish customer profile for dispatching consignments and automated billing."
        maxWidth="lg"
      >
        <form onSubmit={handleCreateSubmit} className="space-y-4 pt-2">
          <div className="grid grid-cols-2 gap-3">
            <Input
              label="First Name"
              placeholder="e.g. Eleanor"
              value={createForm.firstName}
              onChange={(e) => setCreateForm({ ...createForm, firstName: e.target.value })}
              required
            />
            <Input
              label="Last Name"
              placeholder="e.g. Vance"
              value={createForm.lastName}
              onChange={(e) => setCreateForm({ ...createForm, lastName: e.target.value })}
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Email Address (Login & Invoicing)"
              type="email"
              placeholder="client@company.com"
              value={createForm.email}
              onChange={(e) => setCreateForm({ ...createForm, email: e.target.value })}
              required
            />
            <Input
              label="Contact Phone Number"
              placeholder="+1 (555) 000-0000"
              value={createForm.phone}
              onChange={(e) => setCreateForm({ ...createForm, phone: e.target.value })}
            />
          </div>

          <Input
            label="Company / Enterprise Name"
            placeholder="e.g. Apex Global Logistics Inc."
            value={createForm.companyName}
            onChange={(e) => setCreateForm({ ...createForm, companyName: e.target.value })}
          />

          {/* Optional Default Delivery Address Section */}
          <div className="border-t border-slate-100 pt-3 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-800">Default Delivery Address</span>
              <label className="flex items-center gap-2 text-xs text-slate-500 cursor-pointer">
                <input
                  type="checkbox"
                  checked={createForm.includeAddress}
                  onChange={(e) => setCreateForm({ ...createForm, includeAddress: e.target.checked })}
                  className="rounded text-indigo-600 focus:ring-indigo-500"
                />
                Include Initial Address
              </label>
            </div>

            {createForm.includeAddress && (
              <div className="bg-slate-50 p-3 rounded-xl border border-slate-200/80 space-y-3">
                <div className="grid grid-cols-3 gap-2">
                  <Select
                    label="Address Type"
                    value={createForm.label}
                    onChange={(e) => setCreateForm({ ...createForm, label: e.target.value })}
                    options={[
                      { label: 'OFFICE', value: 'OFFICE' },
                      { label: 'WAREHOUSE', value: 'WAREHOUSE' },
                      { label: 'HOME', value: 'HOME' },
                    ]}
                  />
                  <div className="col-span-2">
                    <Input
                      label="Street Address"
                      placeholder="e.g. 742 Evergreen Terrace"
                      value={createForm.street}
                      onChange={(e) => setCreateForm({ ...createForm, street: e.target.value })}
                      required={createForm.includeAddress}
                    />
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-2">
                  <Input
                    label="City"
                    placeholder="Chicago"
                    value={createForm.city}
                    onChange={(e) => setCreateForm({ ...createForm, city: e.target.value })}
                    required={createForm.includeAddress}
                  />
                  <Input
                    label="State / Province"
                    placeholder="IL"
                    value={createForm.state}
                    onChange={(e) => setCreateForm({ ...createForm, state: e.target.value })}
                  />
                  <Input
                    label="Postal Code"
                    placeholder="60601"
                    value={createForm.postalCode}
                    onChange={(e) => setCreateForm({ ...createForm, postalCode: e.target.value })}
                    required={createForm.includeAddress}
                  />
                </div>
              </div>
            )}
          </div>

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsCreateModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={createMutation.isPending}>
              Register Account
            </Button>
          </div>
        </form>
      </Modal>

      {/* Customer Profile Slide-over Drawer */}
      <SlideOverDrawer
        isOpen={!!selectedCustomer}
        onClose={() => setSelectedCustomer(null)}
        title={selectedCustomer ? `${selectedCustomer.firstName} ${selectedCustomer.lastName}` : ''}
        description={selectedCustomer?.companyName ? `${selectedCustomer.companyName} (CUST-00${selectedCustomer.id})` : ''}
        size="lg"
      >
        {selectedCustomer && (
          <div className="space-y-6">
            {/* Quick Actions Header */}
            <div className="flex items-center justify-between bg-indigo-50/60 p-3 rounded-xl border border-indigo-100">
              <div className="text-xs">
                <span className="text-slate-500 block">Account Identifier</span>
                <span className="font-mono font-bold text-indigo-700">CUST-00{selectedCustomer.id}</span>
              </div>
              <Button
                variant="primary"
                size="sm"
                onClick={() => {
                  navigate(`/orders?search=CUST-00${selectedCustomer.id}`);
                  setSelectedCustomer(null);
                }}
                rightIcon={<ExternalLink className="w-3.5 h-3.5" />}
              >
                View Customer Orders
              </Button>
            </div>

            {/* Edit Profile Form */}
            <div className="space-y-3">
              <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500">Edit Profile Attributes</h3>
              <form onSubmit={handleEditSubmit} className="space-y-3 bg-white p-4 rounded-xl border border-slate-200 shadow-xs">
                <div className="grid grid-cols-2 gap-3">
                  <Input
                    label="First Name"
                    value={editForm.firstName}
                    onChange={(e) => setEditForm({ ...editForm, firstName: e.target.value })}
                    required
                  />
                  <Input
                    label="Last Name"
                    value={editForm.lastName}
                    onChange={(e) => setEditForm({ ...editForm, lastName: e.target.value })}
                    required
                  />
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <Input
                    label="Email"
                    type="email"
                    value={editForm.email}
                    onChange={(e) => setEditForm({ ...editForm, email: e.target.value })}
                    required
                  />
                  <Input
                    label="Phone"
                    value={editForm.phone}
                    onChange={(e) => setEditForm({ ...editForm, phone: e.target.value })}
                  />
                </div>
                <Input
                  label="Company Name"
                  value={editForm.companyName}
                  onChange={(e) => setEditForm({ ...editForm, companyName: e.target.value })}
                />
                <div className="flex justify-between items-center pt-2">
                  <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
                    <input
                      type="checkbox"
                      checked={editForm.active}
                      onChange={(e) => setEditForm({ ...editForm, active: e.target.checked })}
                      className="rounded text-indigo-600 focus:ring-indigo-500"
                    />
                    Account Active for Dispatches
                  </label>
                  <Button variant="secondary" size="sm" type="submit" isLoading={updateMutation.isPending}>
                    Save Changes
                  </Button>
                </div>
              </form>
            </div>

            {/* Saved Delivery Addresses */}
            <div className="space-y-3">
              <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Registered Shipping Destinations ({selectedCustomer.addresses?.length || 0})
              </h3>

              <div className="space-y-2">
                {selectedCustomer.addresses && selectedCustomer.addresses.length > 0 ? (
                  selectedCustomer.addresses.map((addr) => (
                    <div
                      key={addr.id}
                      className={`p-3 rounded-xl border text-xs flex items-start justify-between ${
                        addr.isDefault
                          ? 'bg-indigo-50/50 border-indigo-200'
                          : 'bg-white border-slate-200 shadow-xs'
                      }`}
                    >
                      <div className="space-y-0.5">
                        <div className="flex items-center gap-2">
                          <span className="font-semibold text-slate-900">{addr.label || 'DESTINATION'}</span>
                          {addr.isDefault && (
                            <Badge variant="purple" size="sm" dot>Default Shipping Address</Badge>
                          )}
                        </div>
                        <p className="text-slate-700 font-medium">{addr.street}</p>
                        <p className="text-slate-400">
                          {addr.city}, {addr.state} {addr.postalCode}, {addr.country}
                        </p>
                      </div>
                    </div>
                  ))
                ) : (
                  <p className="text-xs text-slate-400 italic py-2">No addresses saved for this customer.</p>
                )}
              </div>
            </div>

            {/* Inline Add New Address Form */}
            <div className="space-y-3 border-t border-slate-100 pt-4">
              <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500">Add New Delivery Address</h3>
              <form onSubmit={handleAddAddressSubmit} className="space-y-3 bg-slate-50 p-4 rounded-xl border border-slate-200">
                <div className="grid grid-cols-3 gap-2">
                  <Select
                    label="Label"
                    value={addressForm.label}
                    onChange={(e) => setAddressForm({ ...addressForm, label: e.target.value })}
                    options={[
                      { label: 'WAREHOUSE', value: 'WAREHOUSE' },
                      { label: 'OFFICE', value: 'OFFICE' },
                      { label: 'HOME', value: 'HOME' },
                    ]}
                  />
                  <div className="col-span-2">
                    <Input
                      label="Street Address"
                      placeholder="e.g. 100 Logistics Way"
                      value={addressForm.street}
                      onChange={(e) => setAddressForm({ ...addressForm, street: e.target.value })}
                      required
                    />
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-2">
                  <Input
                    label="City"
                    placeholder="e.g. Dallas"
                    value={addressForm.city}
                    onChange={(e) => setAddressForm({ ...addressForm, city: e.target.value })}
                    required
                  />
                  <Input
                    label="State"
                    placeholder="TX"
                    value={addressForm.state}
                    onChange={(e) => setAddressForm({ ...addressForm, state: e.target.value })}
                  />
                  <Input
                    label="Postal Code"
                    placeholder="75001"
                    value={addressForm.postalCode}
                    onChange={(e) => setAddressForm({ ...addressForm, postalCode: e.target.value })}
                    required
                  />
                </div>

                <div className="flex justify-between items-center pt-1">
                  <label className="flex items-center gap-2 text-xs text-slate-600">
                    <input
                      type="checkbox"
                      checked={addressForm.isDefault}
                      onChange={(e) => setAddressForm({ ...addressForm, isDefault: e.target.checked })}
                      className="rounded text-indigo-600 focus:ring-indigo-500"
                    />
                    Set as Default
                  </label>
                  <Button variant="primary" size="sm" type="submit" isLoading={addAddressMutation.isPending}>
                    Save Destination
                  </Button>
                </div>
              </form>
            </div>
          </div>
        )}
      </SlideOverDrawer>
    </div>
  );
};
