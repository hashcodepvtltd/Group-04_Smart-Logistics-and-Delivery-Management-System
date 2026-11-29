import React, { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  Bell,
  Mail,
  MessageSquare,
  Smartphone,
  Plus,
  RefreshCw,
  RotateCw,
  AlertCircle,
  Search,
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { SlideOverDrawer } from '@/components/ui/SlideOverDrawer';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import {
  notificationService,
  NotificationResponse,
  NotificationChannel,
  NotificationStatus,
  SendNotificationRequest,
} from '@/services/notificationService';
import { toast } from 'sonner';

const STATUS_VARIANTS: Record<NotificationStatus, 'default' | 'success' | 'warning' | 'danger'> = {
  PENDING: 'warning',
  SENT: 'success',
  FAILED: 'danger',
};

export const NotificationsPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const [channelFilter, setChannelFilter] = useState<string>('ALL');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const eventTypeFilter = 'ALL';
  const [referenceSearch, setReferenceSearch] = useState<string>(searchParams.get('search') || '');

  // Modals & Drawer
  const [selectedNotification, setSelectedNotification] = useState<NotificationResponse | null>(null);
  const [isSendModalOpen, setIsSendModalOpen] = useState(false);

  // Manual Notification Form
  const [sendForm, setSendForm] = useState<SendNotificationRequest>({
    channel: 'EMAIL',
    recipientEmail: '',
    recipientPhone: '',
    subject: '',
    message: '',
    referenceId: '',
    eventType: 'MANUAL_DISPATCH',
  });

  // Query Notifications
  const { data: notifications = [], isLoading, isRefetching, refetch } = useQuery<NotificationResponse[]>({
    queryKey: ['notifications'],
    queryFn: () => notificationService.getAll(),
    staleTime: 15000,
  });

  // Retry Mutation
  const retryMutation = useMutation({
    mutationFn: (id: number) => notificationService.retry(id),
    onSuccess: (retried) => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
      setSelectedNotification(retried);
      toast.success('Notification Retried', {
        description: `Notification #${retried.id} redelivered successfully.`,
      });
    },
    onError: (err: any) => {
      toast.error('Retry Failed', {
        description: err.response?.data?.message || 'Failed to retry notification delivery.',
      });
    },
  });

  // Send Manual Notification Mutation
  const sendMutation = useMutation({
    mutationFn: (req: SendNotificationRequest) => notificationService.send(req),
    onSuccess: (sent) => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
      toast.success('Notification Dispatched', {
        description: `Broadcasted via ${sent.channel} to ${sent.recipientEmail || sent.recipientPhone || 'recipient'}.`,
      });
      setIsSendModalOpen(false);
      resetSendForm();
    },
    onError: (err: any) => {
      toast.error('Dispatch Failed', {
        description: err.response?.data?.message || 'Failed to send notification via server.',
      });
    },
  });

  const resetSendForm = () => {
    setSendForm({
      channel: 'EMAIL',
      recipientEmail: '',
      recipientPhone: '',
      subject: '',
      message: '',
      referenceId: '',
      eventType: 'MANUAL_DISPATCH',
    });
  };

  const handleSendSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!sendForm.subject || !sendForm.message) {
      toast.error('Validation Error', { description: 'Subject and message are required.' });
      return;
    }
    if (sendForm.channel === 'EMAIL' && !sendForm.recipientEmail) {
      toast.error('Validation Error', { description: 'Email address is required for EMAIL channel.' });
      return;
    }
    if (sendForm.channel === 'SMS' && !sendForm.recipientPhone) {
      toast.error('Validation Error', { description: 'Phone number is required for SMS channel.' });
      return;
    }
    sendMutation.mutate(sendForm);
  };

  // Filter notifications
  const filteredNotifications = notifications.filter((n) => {
    if (channelFilter !== 'ALL' && n.channel !== channelFilter) return false;
    if (statusFilter !== 'ALL' && n.status !== statusFilter) return false;
    if (eventTypeFilter !== 'ALL' && n.eventType !== eventTypeFilter) return false;

    if (referenceSearch.trim()) {
      const q = referenceSearch.trim().toLowerCase();
      const matchesRef = n.referenceId && n.referenceId.toLowerCase().includes(q);
      const matchesSubject = n.subject.toLowerCase().includes(q);
      const matchesRecipient =
        (n.recipientEmail && n.recipientEmail.toLowerCase().includes(q)) ||
        (n.recipientPhone && n.recipientPhone.includes(q));
      if (!matchesRef && !matchesSubject && !matchesRecipient) return false;
    }

    return true;
  });

  const columns: Column<NotificationResponse>[] = [
    {
      key: 'channel',
      header: 'Channel',
      render: (n) => {
        const channelIcons: Record<NotificationChannel, React.ReactNode> = {
          EMAIL: <Mail className="w-3.5 h-3.5 text-sky-600" />,
          SMS: <MessageSquare className="w-3.5 h-3.5 text-emerald-600" />,
          PUSH: <Smartphone className="w-3.5 h-3.5 text-indigo-600" />,
        };
        return (
          <div className="flex items-center gap-1.5 font-semibold text-slate-900 text-xs">
            <div className="w-6 h-6 rounded-md bg-slate-100 flex items-center justify-center">
              {channelIcons[n.channel] || <Bell className="w-3.5 h-3.5" />}
            </div>
            <span>{n.channel}</span>
          </div>
        );
      },
    },
    {
      key: 'eventType',
      header: 'Event Trigger',
      render: (n) => (
        <span className="font-mono text-[11px] font-bold text-slate-700 bg-slate-100 px-2 py-0.5 rounded border border-slate-200">
          {n.eventType}
        </span>
      ),
    },
    {
      key: 'recipient',
      header: 'Recipient Target',
      render: (n) => (
        <span className="font-mono text-xs text-slate-800">
          {n.recipientEmail || n.recipientPhone || (n.recipientId ? `User #${n.recipientId}` : 'Broadcast')}
        </span>
      ),
    },
    {
      key: 'subject',
      header: 'Subject & Preview',
      render: (n) => (
        <div className="max-w-md">
          <span className="font-semibold text-slate-900 block truncate">{n.subject}</span>
          <span className="text-[11px] text-slate-400 line-clamp-1">{n.message}</span>
        </div>
      ),
    },
    {
      key: 'referenceId',
      header: 'Reference',
      render: (n) => (
        <span className="font-mono text-xs font-semibold text-indigo-700">
          {n.referenceId || '—'}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      align: 'center',
      render: (n) => (
        <Badge variant={STATUS_VARIANTS[n.status]} dot>
          {n.status}
        </Badge>
      ),
    },
    {
      key: 'sentAt',
      header: 'Timestamp',
      className: 'text-slate-400',
      render: (n) => (
        <span className="text-[11px] font-mono text-slate-400">
          {n.sentAt ? new Date(n.sentAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'}
        </span>
      ),
    },
    {
      key: 'action',
      header: '',
      align: 'right',
      render: (n) => (
        <Button
          variant="ghost"
          size="sm"
          onClick={() => setSelectedNotification(n)}
          className="text-xs text-indigo-600 hover:text-indigo-700"
        >
          Audit &rarr;
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Notification & Alert Broadcasts</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Omnichannel audit logs for customer delivery milestones, driver dispatch SMS, and warehouse alerts.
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
            Sync Feed
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => setIsSendModalOpen(true)}
            leftIcon={<Plus className="w-3.5 h-3.5" />}
          >
            Send Notification
          </Button>
        </div>
      </div>

      {/* Multi-Filter Bar */}
      <div className="bg-white p-4 rounded-xl border border-slate-200 shadow-xs flex flex-col md:flex-row items-stretch md:items-center justify-between gap-3 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          {/* Channel Filter */}
          <div className="flex items-center gap-1.5">
            <span className="text-slate-400 font-semibold uppercase text-[10px]">Channel:</span>
            {['ALL', 'EMAIL', 'SMS', 'PUSH'].map((ch) => (
              <button
                key={ch}
                onClick={() => setChannelFilter(ch)}
                className={`px-2.5 py-1 rounded-md text-xs font-semibold transition-all border ${
                  channelFilter === ch
                    ? 'bg-indigo-600 text-white border-indigo-600 shadow-xs'
                    : 'bg-slate-50 text-slate-600 border-slate-200 hover:bg-slate-100'
                }`}
              >
                {ch}
              </button>
            ))}
          </div>

          <div className="h-4 w-px bg-slate-200 hidden md:block mx-1" />

          {/* Status Filter */}
          <div className="flex items-center gap-1.5">
            <span className="text-slate-400 font-semibold uppercase text-[10px]">Status:</span>
            {['ALL', 'SENT', 'PENDING', 'FAILED'].map((st) => (
              <button
                key={st}
                onClick={() => setStatusFilter(st)}
                className={`px-2.5 py-1 rounded-md text-xs font-semibold transition-all border ${
                  statusFilter === st
                    ? 'bg-indigo-600 text-white border-indigo-600 shadow-xs'
                    : 'bg-slate-50 text-slate-600 border-slate-200 hover:bg-slate-100'
                }`}
              >
                {st}
              </button>
            ))}
          </div>
        </div>

        {/* Reference ID Search Box */}
        <div className="relative w-full md:w-64">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-slate-400" />
          <input
            type="text"
            placeholder="Search ref (ORD-*, INV-*)..."
            value={referenceSearch}
            onChange={(e) => setReferenceSearch(e.target.value)}
            className="w-full pl-8 pr-3 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-600/20 focus:border-indigo-600 focus:bg-white font-mono transition-all"
          />
        </div>
      </div>

      {/* Main Notifications Table */}
      <DataTable
        columns={columns}
        data={filteredNotifications}
        isLoading={isLoading}
        emptyIcon={<Bell className="w-6 h-6 text-slate-400" />}
        emptyTitle="No notification events match criteria"
      />

      {/* Slide-over Notification Audit Drawer */}
      <SlideOverDrawer
        isOpen={!!selectedNotification}
        onClose={() => setSelectedNotification(null)}
        title={selectedNotification ? `Audit: ${selectedNotification.eventType}` : ''}
        description={selectedNotification ? `Dispatched via ${selectedNotification.channel} channel` : ''}
        size="lg"
      >
        {selectedNotification && (
          <div className="space-y-6 text-xs text-slate-800">
            {/* Status & Retry Header */}
            <div className="bg-slate-50 p-4 rounded-xl border border-slate-200/80 flex items-center justify-between">
              <div>
                <span className="text-[10px] text-slate-400 uppercase font-bold block">Delivery State</span>
                <Badge variant={STATUS_VARIANTS[selectedNotification.status]} size="md" dot>
                  {selectedNotification.status}
                </Badge>
              </div>

              {selectedNotification.status === 'FAILED' && (
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => retryMutation.mutate(selectedNotification.id)}
                  isLoading={retryMutation.isPending}
                  leftIcon={<RotateCw className="w-3.5 h-3.5" />}
                >
                  Retry Dispatch
                </Button>
              )}
            </div>

            {/* Error Message if Failed */}
            {selectedNotification.errorMessage && (
              <div className="p-3 bg-rose-50 border border-rose-200 rounded-xl space-y-1">
                <span className="font-bold text-rose-900 flex items-center gap-1.5">
                  <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" /> Gateway Error Diagnostic
                </span>
                <p className="font-mono text-rose-700 text-[11px]">{selectedNotification.errorMessage}</p>
              </div>
            )}

            {/* Notification Target Specs */}
            <div className="p-4 bg-white rounded-xl border border-slate-200 space-y-2.5">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">Payload Metadata</h4>
              <div className="flex justify-between">
                <span className="text-slate-500">Channel Type:</span>
                <span className="font-bold text-slate-900">{selectedNotification.channel}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Recipient Address:</span>
                <span className="font-mono text-slate-900 font-semibold">
                  {selectedNotification.recipientEmail || selectedNotification.recipientPhone || `ID #${selectedNotification.recipientId}`}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Reference ID:</span>
                <span className="font-mono text-indigo-700 font-bold">{selectedNotification.referenceId || 'N/A'}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Trigger Timestamp:</span>
                <span className="font-mono text-slate-600">
                  {new Date(selectedNotification.createdAt).toLocaleString()}
                </span>
              </div>
            </div>

            {/* Rendered Notification Subject & Body */}
            <div className="space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500">Rendered Communication</h4>
              <div className="p-4 bg-white rounded-xl border border-slate-200 space-y-3 shadow-xs">
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-bold block mb-1">Subject Header</span>
                  <h3 className="text-sm font-bold text-slate-900">{selectedNotification.subject}</h3>
                </div>
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-bold block mb-1">Message Body</span>
                  <p className="text-xs text-slate-700 bg-slate-50 p-3 rounded-lg border border-slate-200/80 leading-relaxed font-sans">
                    {selectedNotification.message}
                  </p>
                </div>
              </div>
            </div>
          </div>
        )}
      </SlideOverDrawer>

      {/* Send Manual Notification Modal */}
      <Modal
        isOpen={isSendModalOpen}
        onClose={() => setIsSendModalOpen(false)}
        title="Broadcast Manual Notification"
        description="Emit an immediate notification through the omnichannel notification service."
      >
        <form onSubmit={handleSendSubmit} className="space-y-4 pt-2">
          <div className="grid grid-cols-2 gap-3">
            <Select
              label="Notification Channel"
              value={sendForm.channel}
              onChange={(e) => setSendForm({ ...sendForm, channel: e.target.value as NotificationChannel })}
              options={[
                { label: 'EMAIL Broadcast', value: 'EMAIL' },
                { label: 'SMS Carrier Message', value: 'SMS' },
                { label: 'In-App PUSH Alert', value: 'PUSH' },
              ]}
            />
            <Input
              label="Associated Reference (ORD-* / INV-*)"
              placeholder="e.g. ORD-2026-10041"
              value={sendForm.referenceId || ''}
              onChange={(e) => setSendForm({ ...sendForm, referenceId: e.target.value })}
            />
          </div>

          {sendForm.channel === 'EMAIL' ? (
            <Input
              label="Recipient Email Address"
              type="email"
              placeholder="customer@company.com"
              value={sendForm.recipientEmail || ''}
              onChange={(e) => setSendForm({ ...sendForm, recipientEmail: e.target.value })}
              required
            />
          ) : sendForm.channel === 'SMS' ? (
            <Input
              label="Recipient Phone Number"
              placeholder="+1 (555) 000-0000"
              value={sendForm.recipientPhone || ''}
              onChange={(e) => setSendForm({ ...sendForm, recipientPhone: e.target.value })}
              required
            />
          ) : (
            <Input
              label="Recipient User ID"
              type="number"
              placeholder="101"
              value={sendForm.recipientId || ''}
              onChange={(e) => setSendForm({ ...sendForm, recipientId: parseInt(e.target.value, 10) || undefined })}
              required
            />
          )}

          <Input
            label="Notification Subject"
            placeholder="e.g. Consignment Out for Delivery"
            value={sendForm.subject}
            onChange={(e) => setSendForm({ ...sendForm, subject: e.target.value })}
            required
          />

          <div className="space-y-1.5 text-left">
            <label className="block text-xs font-semibold text-slate-700">Message Body</label>
            <textarea
              className="block w-full rounded-lg border border-slate-300 bg-white py-2 px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:outline-none focus:ring-2 focus:ring-indigo-600/20"
              rows={3}
              placeholder="Enter message text..."
              value={sendForm.message}
              onChange={(e) => setSendForm({ ...sendForm, message: e.target.value })}
              required
            />
          </div>

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsSendModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={sendMutation.isPending}>
              Dispatch Alert
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
