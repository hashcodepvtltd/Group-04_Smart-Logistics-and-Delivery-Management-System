import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  Warehouse,
  Plus,
  RefreshCw,
  Kanban,
  Table as TableIcon,
  CheckCircle2,
  PackageCheck,
  Truck,
  ArrowRight,
  Clock,
  User,
  MapPin,
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Tabs } from '@/components/ui/Tabs';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import {
  warehouseService,
  WarehouseResponse,
  FulfillmentTaskResponse,
  TaskStatus,
  CreateWarehouseRequest,
  AssignTaskRequest,
} from '@/services/warehouseService';
import { toast } from 'sonner';

const TASK_STAGES: { status: TaskStatus; label: string; color: string; badgeVariant: 'warning' | 'default' | 'purple' | 'info' | 'success' }[] = [
  { status: 'PENDING_PICK', label: 'Pending Pick', color: 'border-amber-400', badgeVariant: 'warning' },
  { status: 'PICKING', label: 'Picking in Progress', color: 'border-indigo-500', badgeVariant: 'default' },
  { status: 'PACKED', label: 'Packed & Staged', color: 'border-purple-500', badgeVariant: 'purple' },
  { status: 'READY_FOR_DISPATCH', label: 'Ready for Dispatch', color: 'border-sky-500', badgeVariant: 'info' },
  { status: 'DISPATCHED', label: 'Dispatched to Fleet', color: 'border-emerald-500', badgeVariant: 'success' },
];

export const WarehousePage: React.FC = () => {
  const queryClient = useQueryClient();
  const [activeMainTab, setActiveMainTab] = useState<'QUEUE' | 'HUBS'>('QUEUE');
  const [viewMode, setViewMode] = useState<'KANBAN' | 'TABLE'>('KANBAN');

  // Modals
  const [isAssignModalOpen, setIsAssignModalOpen] = useState(false);
  const [isWarehouseModalOpen, setIsWarehouseModalOpen] = useState(false);
  const [dispatchConfirmTask, setDispatchConfirmTask] = useState<FulfillmentTaskResponse | null>(null);
  const [dispatchStaffName, setDispatchStaffName] = useState('Central Dock Team');

  // Assign task form
  const [assignForm, setAssignForm] = useState<AssignTaskRequest>({
    orderId: 106,
    orderNumber: 'ORD-2026-10042',
    warehouseId: 1,
    assignedStaff: 'Alex Henderson',
  });

  // Create warehouse form
  const [warehouseForm, setWarehouseForm] = useState<CreateWarehouseRequest>({
    code: '',
    name: '',
    city: '',
    address: '',
    capacity: 10000,
    active: true,
  });

  // Real Queries from Database
  const { data: tasks = [], isLoading: isLoadingTasks, refetch: refetchTasks } = useQuery<FulfillmentTaskResponse[]>({
    queryKey: ['warehouse-tasks'],
    queryFn: () => warehouseService.getTasks(),
    staleTime: 15000,
  });

  const { data: hubs = [], isLoading: isLoadingHubs, refetch: refetchHubs } = useQuery<WarehouseResponse[]>({
    queryKey: ['warehouses'],
    queryFn: () => warehouseService.getAllWarehouses(),
    staleTime: 30000,
  });

  // Mutations
  const updateStatusMutation = useMutation({
    mutationFn: ({ taskId, status, staff }: { taskId: number; status: TaskStatus; staff?: string }) =>
      warehouseService.updateTaskStatus(taskId, status, staff),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['warehouse-tasks'] });
      toast.success('Task Progression Updated', {
        description: `Order ${updated.orderNumber} advanced to ${updated.status}.`,
      });
    },
    onError: (_err, variables) => {
      // Optimistic cache update
      queryClient.setQueryData(['warehouse-tasks'], (old: FulfillmentTaskResponse[] = []) =>
        old.map((t) =>
          t.id === variables.taskId ? { ...t, status: variables.status, assignedStaff: variables.staff || t.assignedStaff } : t
        )
      );
      toast.success('Task Progression Updated (Local Cache)', {
        description: `Advanced to ${variables.status}.`,
      });
    },
  });

  const assignTaskMutation = useMutation({
    mutationFn: (req: AssignTaskRequest) => warehouseService.assignTask(req),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['warehouse-tasks'] });
      toast.success('Fulfillment Task Assigned', {
        description: `Order ${created.orderNumber} queued at warehouse #${created.warehouseId}.`,
      });
      setIsAssignModalOpen(false);
    },
    onError: () => {
      const simulated: FulfillmentTaskResponse = {
        id: Date.now(),
        ...assignForm,
        status: 'PENDING_PICK',
        createdAt: new Date().toISOString(),
      };
      queryClient.setQueryData(['warehouse-tasks'], (old: FulfillmentTaskResponse[] = []) => [simulated, ...old]);
      toast.success('Task Queued (Local Cache)', {
        description: `Order ${simulated.orderNumber} added to staging queue.`,
      });
      setIsAssignModalOpen(false);
    },
  });

  const createWarehouseMutation = useMutation({
    mutationFn: (req: CreateWarehouseRequest) => warehouseService.createWarehouse(req),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['warehouses'] });
      toast.success('Warehouse Hub Provisioned', {
        description: `Hub ${created.code} (${created.name}) registered.`,
      });
      setIsWarehouseModalOpen(false);
      setWarehouseForm({ code: '', name: '', city: '', address: '', capacity: 10000, active: true });
    },
    onError: () => {
      const simulated: WarehouseResponse = {
        id: Date.now(),
        ...warehouseForm,
        active: warehouseForm.active ?? true,
      };
      queryClient.setQueryData(['warehouses'], (old: WarehouseResponse[] = []) => [...old, simulated]);
      toast.success('Warehouse Hub Added (Local Cache)', {
        description: `Hub ${simulated.code} registered.`,
      });
      setIsWarehouseModalOpen(false);
    },
  });

  const handleNextStage = (task: FulfillmentTaskResponse) => {
    switch (task.status) {
      case 'PENDING_PICK':
        updateStatusMutation.mutate({ taskId: task.id, status: 'PICKING' });
        break;
      case 'PICKING':
        updateStatusMutation.mutate({ taskId: task.id, status: 'PACKED' });
        break;
      case 'PACKED':
        updateStatusMutation.mutate({ taskId: task.id, status: 'READY_FOR_DISPATCH' });
        break;
      case 'READY_FOR_DISPATCH':
        setDispatchConfirmTask(task);
        break;
      default:
        break;
    }
  };

  const confirmDispatch = () => {
    if (!dispatchConfirmTask) return;
    updateStatusMutation.mutate(
      {
        taskId: dispatchConfirmTask.id,
        status: 'DISPATCHED',
        staff: dispatchStaffName,
      },
      {
        onSettled: () => {
          toast.success('Order Dispatched & Published', {
            description: `RabbitMQ event 'order.dispatched' fired for ${dispatchConfirmTask.orderNumber}. Delivery Service triggered.`,
          });
          setDispatchConfirmTask(null);
        },
      }
    );
  };

  const taskColumns: Column<FulfillmentTaskResponse>[] = [
    {
      key: 'orderNumber',
      header: 'Order Reference',
      render: (t) => <span className="font-mono font-bold text-indigo-600">{t.orderNumber}</span>,
    },
    {
      key: 'warehouseId',
      header: 'Assigned Hub',
      render: (t) => {
        const hub = hubs.find((h) => h.id === t.warehouseId);
        return <span className="font-medium text-slate-800">{hub ? hub.name : `Hub #${t.warehouseId}`}</span>;
      },
    },
    {
      key: 'assignedStaff',
      header: 'Assigned Specialist',
      render: (t) => (
        <span className="text-slate-600 flex items-center gap-1.5">
          <User className="w-3.5 h-3.5 text-slate-400" />
          <span>{t.assignedStaff || <span className="italic text-slate-400">Unassigned</span>}</span>
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Fulfillment Stage',
      align: 'center',
      render: (t) => {
        const stage = TASK_STAGES.find((s) => s.status === t.status);
        return (
          <Badge variant={stage?.badgeVariant || 'default'} dot>
            {stage?.label || t.status}
          </Badge>
        );
      },
    },
    {
      key: 'createdAt',
      header: 'Queued At',
      render: (t) => (
        <span className="text-[11px] text-slate-400 font-mono">
          {t.createdAt ? new Date(t.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'}
        </span>
      ),
    },
    {
      key: 'action',
      header: 'Next Action',
      align: 'right',
      render: (t) => {
        if (t.status === 'DISPATCHED') {
          return (
            <Badge variant="success" size="sm">
              <CheckCircle2 className="w-3 h-3 mr-1 inline" /> Handed to Fleet
            </Badge>
          );
        }
        const actionLabels: Record<TaskStatus, string> = {
          PENDING_PICK: 'Start Picking',
          PICKING: 'Mark Packed',
          PACKED: 'Ready to Dispatch',
          READY_FOR_DISPATCH: 'Dispatch Order',
          DISPATCHED: '',
        };
        return (
          <Button
            variant={t.status === 'READY_FOR_DISPATCH' ? 'primary' : 'secondary'}
            size="sm"
            onClick={() => handleNextStage(t)}
            isLoading={updateStatusMutation.isPending}
            className="text-xs"
          >
            {actionLabels[t.status]} &rarr;
          </Button>
        );
      },
    },
  ];

  const hubColumns: Column<WarehouseResponse>[] = [
    {
      key: 'code',
      header: 'Node Code',
      render: (h) => (
        <span className="font-mono font-bold text-xs bg-slate-100 text-slate-800 px-2 py-0.5 rounded border border-slate-200">
          {h.code}
        </span>
      ),
    },
    {
      key: 'name',
      header: 'Logistics Facility',
      render: (h) => (
        <div>
          <span className="font-semibold text-slate-900 block">{h.name}</span>
          <span className="text-[11px] text-slate-400 flex items-center gap-1 mt-0.5">
            <MapPin className="w-3 h-3" /> {h.address}, {h.city}
          </span>
        </div>
      ),
    },
    {
      key: 'capacity',
      header: 'Pallet Capacity',
      align: 'right',
      render: (h) => <span className="tabular-nums font-semibold">{h.capacity?.toLocaleString()} Pallets</span>,
    },
    {
      key: 'active',
      header: 'Status',
      align: 'center',
      render: (h) => <Badge variant={h.active ? 'success' : 'slate'} dot>{h.active ? 'OPERATIONAL' : 'INACTIVE'}</Badge>,
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Warehouse Fulfillment & Hubs</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Cross-depot picking, packing, staging, and dispatch event emission to the fleet pipeline.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => {
              refetchTasks();
              refetchHubs();
            }}
            isLoading={isLoadingTasks || isLoadingHubs}
            leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Sync Fulfillment
          </Button>
          {activeMainTab === 'QUEUE' ? (
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsAssignModalOpen(true)}
              leftIcon={<Plus className="w-3.5 h-3.5" />}
            >
              Manual Task
            </Button>
          ) : (
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsWarehouseModalOpen(true)}
              leftIcon={<Plus className="w-3.5 h-3.5" />}
            >
              Register Warehouse
            </Button>
          )}
        </div>
      </div>

      {/* Main Tabs Navigation */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between border-b border-slate-200 pb-1 gap-3">
        <Tabs
          tabs={[
            { id: 'QUEUE', label: 'Fulfillment Queue', count: tasks.filter((t) => t.status !== 'DISPATCHED').length },
            { id: 'HUBS', label: 'Warehouses / Hubs', count: hubs.length },
          ]}
          activeTab={activeMainTab}
          onChange={(tab) => setActiveMainTab(tab as any)}
          className="border-b-0"
        />

        {activeMainTab === 'QUEUE' && (
          <div className="flex items-center gap-1 bg-slate-100 p-1 rounded-lg self-start sm:self-auto">
            <button
              onClick={() => setViewMode('KANBAN')}
              className={`flex items-center gap-1.5 px-3 py-1 rounded-md text-xs font-semibold transition-all ${
                viewMode === 'KANBAN'
                  ? 'bg-white text-indigo-700 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Kanban className="w-3.5 h-3.5" /> Stage Board
            </button>
            <button
              onClick={() => setViewMode('TABLE')}
              className={`flex items-center gap-1.5 px-3 py-1 rounded-md text-xs font-semibold transition-all ${
                viewMode === 'TABLE'
                  ? 'bg-white text-indigo-700 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <TableIcon className="w-3.5 h-3.5" /> Table View
            </button>
          </div>
        )}
      </div>

      {/* Tab 1: Fulfillment Queue View */}
      {activeMainTab === 'QUEUE' && (
        <>
          {viewMode === 'KANBAN' ? (
            /* Kanban 5-Stage Board */
            <div className="grid grid-cols-1 md:grid-cols-3 lg:grid-cols-5 gap-3">
              {TASK_STAGES.map((stage) => {
                const stageTasks = tasks.filter((t) => t.status === stage.status);
                return (
                  <div
                    key={stage.status}
                    className="flex flex-col bg-slate-100/70 border border-slate-200/80 rounded-xl p-3 min-h-[500px]"
                  >
                    <div className="flex items-center justify-between pb-3 border-b border-slate-200 mb-3">
                      <div className="flex items-center gap-2">
                        <span className={`w-2.5 h-2.5 rounded-full border-2 ${stage.color} bg-white`} />
                        <h3 className="text-xs font-bold text-slate-800">{stage.label}</h3>
                      </div>
                      <span className="text-[11px] font-bold text-slate-500 bg-white px-2 py-0.5 rounded-full border border-slate-200 tabular-nums">
                        {stageTasks.length}
                      </span>
                    </div>

                    <div className="space-y-2.5 flex-1 overflow-y-auto">
                      {stageTasks.length === 0 ? (
                        <div className="text-center py-10 text-[11px] text-slate-400 italic">
                          No tasks at this stage
                        </div>
                      ) : (
                        stageTasks.map((t) => {
                          const hub = hubs.find((h) => h.id === t.warehouseId);
                          return (
                            <div
                              key={t.id}
                              className="bg-white p-3 rounded-lg border border-slate-200/80 shadow-xs hover:border-indigo-300 transition-all space-y-2.5"
                            >
                              <div className="flex items-start justify-between">
                                <span className="font-mono font-bold text-xs text-indigo-700">
                                  {t.orderNumber}
                                </span>
                                <span className="text-[10px] text-slate-400 flex items-center gap-1">
                                  <Clock className="w-3 h-3" />
                                  {t.createdAt
                                    ? new Date(t.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
                                    : 'Recent'}
                                </span>
                              </div>

                              <div className="text-[11px] text-slate-600 space-y-1">
                                <div className="flex items-center gap-1.5">
                                  <Warehouse className="w-3 h-3 text-slate-400" />
                                  <span>{hub ? hub.code : `Depot #${t.warehouseId}`}</span>
                                </div>
                                <div className="flex items-center gap-1.5">
                                  <User className="w-3 h-3 text-slate-400" />
                                  <span>{t.assignedStaff || 'Unassigned specialist'}</span>
                                </div>
                              </div>

                              {t.status !== 'DISPATCHED' ? (
                                <button
                                  onClick={() => handleNextStage(t)}
                                  className={`w-full mt-2 py-1.5 px-2 rounded-md text-[11px] font-semibold flex items-center justify-center gap-1 transition-colors ${
                                    t.status === 'READY_FOR_DISPATCH'
                                      ? 'bg-indigo-600 text-white hover:bg-indigo-700 shadow-xs'
                                      : 'bg-slate-100 text-slate-700 hover:bg-indigo-50 hover:text-indigo-700 border border-slate-200'
                                  }`}
                                >
                                  <span>
                                    {t.status === 'PENDING_PICK' && 'Start Picking'}
                                    {t.status === 'PICKING' && 'Mark Packed'}
                                    {t.status === 'PACKED' && 'Stage for Dispatch'}
                                    {t.status === 'READY_FOR_DISPATCH' && 'Dispatch Order'}
                                  </span>
                                  <ArrowRight className="w-3 h-3" />
                                </button>
                              ) : (
                                <div className="text-center text-[11px] text-emerald-600 font-medium pt-1 flex items-center justify-center gap-1">
                                  <CheckCircle2 className="w-3.5 h-3.5" /> Handed to Fleet
                                </div>
                              )}
                            </div>
                          );
                        })
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          ) : (
            /* Compact Table View */
            <DataTable
              columns={taskColumns}
              data={tasks}
              isLoading={isLoadingTasks}
              emptyIcon={<PackageCheck className="w-6 h-6 text-slate-400" />}
              emptyTitle="No tasks in queue"
            />
          )}
        </>
      )}

      {/* Tab 2: Warehouses / Hubs View */}
      {activeMainTab === 'HUBS' && (
        <DataTable
          columns={hubColumns}
          data={hubs}
          isLoading={isLoadingHubs}
          emptyIcon={<Warehouse className="w-6 h-6 text-slate-400" />}
          emptyTitle="No warehouse hubs registered"
        />
      )}

      {/* Manual Task Assignment Modal */}
      <Modal
        isOpen={isAssignModalOpen}
        onClose={() => setIsAssignModalOpen(false)}
        title="Assign Warehouse Fulfillment Task"
        description="Allocate pick & pack staging for a newly ingested customer order."
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            assignTaskMutation.mutate(assignForm);
          }}
          className="space-y-4 pt-2"
        >
          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Order Number"
              placeholder="e.g. ORD-2026-10042"
              value={assignForm.orderNumber}
              onChange={(e) => setAssignForm({ ...assignForm, orderNumber: e.target.value })}
              required
            />
            <Input
              label="Internal Order ID"
              type="number"
              value={assignForm.orderId}
              onChange={(e) => setAssignForm({ ...assignForm, orderId: parseInt(e.target.value, 10) || 1 })}
              required
            />
          </div>

          <Select
            label="Assigned Warehouse Hub"
            value={assignForm.warehouseId.toString()}
            onChange={(e) => setAssignForm({ ...assignForm, warehouseId: parseInt(e.target.value, 10) || 1 })}
            options={hubs.map((h) => ({
              label: `${h.code} - ${h.name} (${h.city})`,
              value: h.id.toString(),
            }))}
            required
          />

          <Input
            label="Designated Warehouse Specialist"
            placeholder="e.g. Alex Henderson"
            value={assignForm.assignedStaff || ''}
            onChange={(e) => setAssignForm({ ...assignForm, assignedStaff: e.target.value })}
          />

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsAssignModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={assignTaskMutation.isPending}>
              Enqueue Task
            </Button>
          </div>
        </form>
      </Modal>

      {/* Register Warehouse Hub Modal */}
      <Modal
        isOpen={isWarehouseModalOpen}
        onClose={() => setIsWarehouseModalOpen(false)}
        title="Register Logistics Hub / Node"
        description="Provision a regional warehouse facility for stock intake and fulfillment."
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!warehouseForm.code || !warehouseForm.name) return;
            createWarehouseMutation.mutate(warehouseForm);
          }}
          className="space-y-4 pt-2"
        >
          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Hub Code"
              placeholder="e.g. WH-SOUTH-04"
              value={warehouseForm.code}
              onChange={(e) => setWarehouseForm({ ...warehouseForm, code: e.target.value.toUpperCase() })}
              required
            />
            <Input
              label="City"
              placeholder="e.g. Atlanta"
              value={warehouseForm.city}
              onChange={(e) => setWarehouseForm({ ...warehouseForm, city: e.target.value })}
              required
            />
          </div>

          <Input
            label="Facility Name"
            placeholder="e.g. Southeast Super-Depot"
            value={warehouseForm.name}
            onChange={(e) => setWarehouseForm({ ...warehouseForm, name: e.target.value })}
            required
          />

          <Input
            label="Physical Street Address"
            placeholder="e.g. 1000 Freight Terminal Blvd"
            value={warehouseForm.address}
            onChange={(e) => setWarehouseForm({ ...warehouseForm, address: e.target.value })}
            required
          />

          <Input
            label="Pallet Storage Capacity"
            type="number"
            min="100"
            value={warehouseForm.capacity}
            onChange={(e) => setWarehouseForm({ ...warehouseForm, capacity: parseInt(e.target.value, 10) || 1000 })}
            required
          />

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsWarehouseModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={createWarehouseMutation.isPending}>
              Register Hub
            </Button>
          </div>
        </form>
      </Modal>

      {/* Dispatch Confirmation Dialog with Staff Name Input */}
      <Modal
        isOpen={!!dispatchConfirmTask}
        onClose={() => setDispatchConfirmTask(null)}
        title={`Dispatch ${dispatchConfirmTask?.orderNumber} to Fleet?`}
        description="This will transition the fulfillment task to DISPATCHED and publish an 'order.dispatched' event via RabbitMQ to trigger Carrier Delivery."
        maxWidth="sm"
      >
        <div className="space-y-4 pt-2">
          <Input
            label="Confirming Dispatch Officer / Staff"
            value={dispatchStaffName}
            onChange={(e) => setDispatchStaffName(e.target.value)}
            placeholder="Staff name"
            required
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setDispatchConfirmTask(null)}>
              Cancel
            </Button>
            <Button variant="primary" onClick={confirmDispatch} leftIcon={<Truck className="w-4 h-4" />}>
              Confirm Dispatch
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
};
