import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  Search,
  MapPin,
  Clock,
  Calendar,
  Navigation,
  Plus,
  RefreshCw,
  ExternalLink,
  Globe,
  AlertCircle,
} from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import {
  trackingService,
  ShipmentTrackingResponse,
  AddCheckpointRequest,
} from '@/services/trackingService';
import { toast } from 'sonner';

export const TrackingPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const urlQuery = searchParams.get('q') || searchParams.get('query') || '';
  const [searchInput, setSearchInput] = useState(urlQuery);
  const [activeCode, setActiveCode] = useState(urlQuery);

  // Modals state
  const [isCheckpointModalOpen, setIsCheckpointModalOpen] = useState(false);
  const [isEtaModalOpen, setIsEtaModalOpen] = useState(false);

  // Form states
  const [checkpointForm, setCheckpointForm] = useState<AddCheckpointRequest>({
    status: 'IN_TRANSIT',
    location: '',
    latitude: 6.9271,
    longitude: 79.8612,
    description: '',
  });

  const [etaInput, setEtaInput] = useState<string>(
    new Date(Date.now() + 86400000).toISOString().slice(0, 16)
  );

  useEffect(() => {
    const q = searchParams.get('q') || searchParams.get('query');
    if (q && q !== activeCode) {
      setSearchInput(q);
      setActiveCode(q);
    }
  }, [searchParams]);

  // Query Tracking Data
  const { data: tracking, isLoading, isRefetching, refetch } = useQuery<ShipmentTrackingResponse | null>({
    queryKey: ['tracking', activeCode],
    queryFn: async () => {
      if (!activeCode) return null;
      if (activeCode.toUpperCase().startsWith('ORD-')) {
        return await trackingService.getByOrderNumber(activeCode);
      }
      return await trackingService.getByTrackingNumber(activeCode);
    },
    enabled: Boolean(activeCode),
    staleTime: 10000,
  });

  // Add Checkpoint Mutation
  const addCheckpointMutation = useMutation({
    mutationFn: (req: AddCheckpointRequest) =>
      trackingService.addCheckpoint(tracking?.trackingNumber || activeCode, req),
    onSuccess: (updated) => {
      queryClient.setQueryData(['tracking', activeCode], updated);
      toast.success('Checkpoint Registered', {
        description: `GPS checkpoint saved at ${checkpointForm.location}.`,
      });
      setIsCheckpointModalOpen(false);
      setCheckpointForm({ status: 'IN_TRANSIT', location: '', latitude: 6.9271, longitude: 79.8612, description: '' });
    },
    onError: (err: any) => {
      toast.error('Checkpoint Failed', {
        description: err.response?.data?.message || 'Failed to record GPS checkpoint.',
      });
    },
  });

  // Update ETA Mutation
  const updateEtaMutation = useMutation({
    mutationFn: (isoDate: string) =>
      trackingService.updateEta(tracking?.trackingNumber || activeCode, isoDate),
    onSuccess: (updated) => {
      queryClient.setQueryData(['tracking', activeCode], updated);
      toast.success('ETA Updated', { description: 'Carrier arrival schedule adjusted.' });
      setIsEtaModalOpen(false);
    },
    onError: (err: any) => {
      toast.error('ETA Update Failed', {
        description: err.response?.data?.message || 'Failed to update ETA.',
      });
    },
  });

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!searchInput.trim()) return;
    const clean = searchInput.trim().toUpperCase();
    setActiveCode(clean);
    setSearchParams({ q: clean });
  };

  const handleUseColomboCoords = () => {
    setCheckpointForm({
      ...checkpointForm,
      location: 'Colombo Harbor Terminal Gate 3',
      latitude: 6.9271,
      longitude: 79.8612,
      description: 'Cargo scanned at Port Authority container checkpoint',
    });
  };

  const activeTracking = tracking || null;

  return (
    <div className="space-y-6">
      {/* Hero Search Bar */}
      <div className="bg-white p-6 rounded-2xl border border-slate-200/80 shadow-xs space-y-3">
        <div className="max-w-xl">
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Live Shipment GPS Telemetry</h1>
          <p className="text-xs text-slate-500 mt-1">
            Real-time multi-depot milestone audit trail, satellite GPS telemetry, and driver checkpoints.
          </p>
        </div>

        <form onSubmit={handleSearchSubmit} className="flex gap-2 max-w-2xl">
          <div className="relative flex-1">
            <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <input
              type="text"
              placeholder="Search by Tracking # (TRK-*) or Order # (ORD-*)..."
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              className="w-full pl-10 pr-4 py-2 text-sm bg-slate-50 border border-slate-300 rounded-xl placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-600/20 focus:border-indigo-600 focus:bg-white font-mono transition-all"
            />
          </div>
          <Button variant="primary" type="submit" leftIcon={<Navigation className="w-4 h-4" />}>
            Track Consignment
          </Button>
          <Button
            variant="secondary"
            type="button"
            onClick={() => refetch()}
            isLoading={isLoading || isRefetching}
            title="Refresh Telemetry"
          >
            <RefreshCw className="w-4 h-4" />
          </Button>
        </form>
      </div>

      {/* State A: Prompt when no code searched */}
      {!activeCode && (
        <Card className="p-8 text-center bg-white border border-slate-200/80">
          <Navigation className="w-8 h-8 text-indigo-500 mx-auto mb-2 opacity-80" />
          <h3 className="text-sm font-semibold text-slate-800">No Consignment Selected</h3>
          <p className="text-xs text-slate-500 max-w-sm mx-auto mt-1">
            Enter a tracking number (e.g. TRK-...) or order number (e.g. ORD-...) above to view live GPS telemetry and milestone checkpoints.
          </p>
        </Card>
      )}

      {/* State B: Loading State */}
      {activeCode && isLoading && (
        <Card className="p-12 text-center bg-white border border-slate-200/80">
          <RefreshCw className="w-6 h-6 text-indigo-600 mx-auto animate-spin mb-2" />
          <p className="text-xs text-slate-500">Querying live tracking telemetry for {activeCode}...</p>
        </Card>
      )}

      {/* State C: Not Found State */}
      {activeCode && !isLoading && !activeTracking && (
        <Card className="p-8 text-center bg-white border border-slate-200/80">
          <AlertCircle className="w-8 h-8 text-amber-500 mx-auto mb-2" />
          <h3 className="text-sm font-semibold text-slate-800">No Tracking Record Found</h3>
          <p className="text-xs text-slate-500 max-w-sm mx-auto mt-1">
            No active shipment or delivery was found matching "{activeCode}". Please verify the code or check Deliveries.
          </p>
        </Card>
      )}

      {/* State D: Tracking Result */}
      {activeTracking && (
        <>
          {/* Shipment Summary Banner */}
          <Card className="border-t-4 border-t-indigo-600 overflow-hidden">
            <CardContent className="p-6 space-y-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-100">
                <div>
                  <div className="flex items-center gap-2.5">
                    <span className="font-mono text-xl font-bold text-slate-900">
                      {activeTracking.trackingNumber}
                    </span>
                    <Badge variant="info" size="md" dot>
                      {activeTracking.currentStatus?.replace(/_/g, ' ') || 'IN TRANSIT'}
                    </Badge>
                  </div>
                  <div className="text-xs text-slate-500 mt-1 flex items-center gap-2">
                    <span>Associated Order Reference:</span>
                    <span className="font-mono font-bold text-slate-800">{activeTracking.orderNumber}</span>
                  </div>
                </div>

                <div className="flex items-center gap-2">
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => {
                      setEtaInput(
                        activeTracking.estimatedDeliveryTime
                          ? new Date(activeTracking.estimatedDeliveryTime).toISOString().slice(0, 16)
                          : new Date().toISOString().slice(0, 16)
                      );
                      setIsEtaModalOpen(true);
                    }}
                    leftIcon={<Calendar className="w-3.5 h-3.5" />}
                  >
                    Edit ETA
                  </Button>
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={() => setIsCheckpointModalOpen(true)}
                    leftIcon={<Plus className="w-3.5 h-3.5" />}
                  >
                    Add GPS Checkpoint
                  </Button>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 text-xs">
                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200/80">
                  <span className="text-slate-400 block font-semibold uppercase text-[10px]">Current Location</span>
                  <span className="font-semibold text-slate-900 mt-0.5 block flex items-center gap-1.5">
                    <MapPin className="w-3.5 h-3.5 text-indigo-600 shrink-0" />
                    {activeTracking.currentLocation || 'Consignment staging hub'}
                  </span>
                </div>

                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200/80">
                  <span className="text-slate-400 block font-semibold uppercase text-[10px]">Estimated Delivery (ETA)</span>
                  <span className="font-semibold text-emerald-700 mt-0.5 block flex items-center gap-1.5">
                    <Clock className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
                    {activeTracking.estimatedDeliveryTime
                      ? new Date(activeTracking.estimatedDeliveryTime).toLocaleString()
                      : 'Pending carrier calculation'}
                  </span>
                </div>

                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200/80">
                  <span className="text-slate-400 block font-semibold uppercase text-[10px]">Checkpoints Recorded</span>
                  <span className="font-semibold text-slate-900 mt-0.5 block tabular-nums">
                    {activeTracking.checkpoints?.length || 0} milestone scans
                  </span>
                </div>
              </div>
            </CardContent>
          </Card>

          {/* Visual Vertical Checkpoint Timeline */}
          <Card>
            <CardHeader>
              <CardTitle>Milestone Audit & GPS Route Progression</CardTitle>
            </CardHeader>
            <CardContent className="pt-2 pb-8">
              {activeTracking.checkpoints && activeTracking.checkpoints.length > 0 ? (
                <ol className="relative border-l-2 border-indigo-200 ml-4 space-y-8 py-2">
                  {activeTracking.checkpoints.map((cp, idx) => {
                    const isLast = idx === activeTracking.checkpoints.length - 1;
                    return (
                      <li key={cp.id || idx} className="ml-6 group">
                        {/* Status Dot */}
                        <span
                          className={`absolute -left-[9px] flex items-center justify-center w-4 h-4 rounded-full ring-4 ring-white ${
                            isLast ? 'bg-emerald-500 animate-pulse' : 'bg-indigo-600'
                          }`}
                        />

                        <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-1">
                          <div>
                            <div className="flex items-center gap-2">
                              <h4 className="text-xs font-bold text-slate-900">{cp.status.replace(/_/g, ' ')}</h4>
                              <span className="text-xs font-medium text-slate-600">&bull; {cp.location}</span>
                            </div>
                            <p className="text-xs text-slate-500 mt-1 max-w-xl">{cp.description}</p>
                          </div>

                          <div className="flex sm:flex-col sm:items-end gap-2 text-right">
                            <time className="text-[11px] font-mono text-slate-400">
                              {cp.timestamp ? new Date(cp.timestamp).toLocaleString() : 'Recent'}
                            </time>

                            {/* Clickable GPS Coordinate Chip opening Google Maps */}
                            {cp.latitude != null && cp.longitude != null && !isNaN(Number(cp.latitude)) && !isNaN(Number(cp.longitude)) && (
                              <a
                                href={`https://www.google.com/maps?q=${cp.latitude},${cp.longitude}`}
                                target="_blank"
                                rel="noreferrer"
                                className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-mono font-semibold bg-indigo-50 text-indigo-700 border border-indigo-200 hover:bg-indigo-100 transition-colors"
                                title="Open satellite coordinates on Google Maps"
                              >
                                <Globe className="w-3 h-3" />
                                <span>{Number(cp.latitude).toFixed(4)}, {Number(cp.longitude).toFixed(4)}</span>
                                <ExternalLink className="w-2.5 h-2.5" />
                              </a>
                            )}
                          </div>
                        </div>
                      </li>
                    );
                  })}
                </ol>
              ) : (
                <div className="py-12 text-center text-xs text-slate-400">
                  No checkpoints recorded yet. Use 'Add GPS Checkpoint' to log telemetry scans.
                </div>
              )}
            </CardContent>
          </Card>

          {/* Add GPS Checkpoint Modal */}
          <Modal
            isOpen={isCheckpointModalOpen}
            onClose={() => setIsCheckpointModalOpen(false)}
            title="Register GPS Milestone Checkpoint"
            description={`Record satellite telemetry for consignment ${activeTracking.trackingNumber}.`}
          >
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!checkpointForm.location) return;
                addCheckpointMutation.mutate(checkpointForm);
              }}
              className="space-y-4 pt-2"
            >
              <div className="flex justify-end">
                <button
                  type="button"
                  onClick={handleUseColomboCoords}
                  className="text-[11px] font-semibold text-indigo-600 hover:text-indigo-800 flex items-center gap-1"
                >
                  <MapPin className="w-3 h-3" /> Use Colombo Sample Coords
                </button>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <Select
                  label="Checkpoint Status"
                  value={checkpointForm.status}
                  onChange={(e) => setCheckpointForm({ ...checkpointForm, status: e.target.value })}
                  options={[
                    { label: 'IN_TRANSIT', value: 'IN_TRANSIT' },
                    { label: 'HIGHWAY_TRANSIT', value: 'HIGHWAY_TRANSIT' },
                    { label: 'ARRIVED_AT_HUB', value: 'ARRIVED_AT_HUB' },
                    { label: 'OUT_FOR_DELIVERY', value: 'OUT_FOR_DELIVERY' },
                    { label: 'DELIVERED', value: 'DELIVERED' },
                  ]}
                />
                <Input
                  label="Location Landmark / Depot"
                  placeholder="e.g. O'Hare Sorting Portal Gate 2"
                  value={checkpointForm.location}
                  onChange={(e) => setCheckpointForm({ ...checkpointForm, location: e.target.value })}
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <Input
                  label="Latitude"
                  type="number"
                  step="0.0001"
                  value={checkpointForm.latitude !== undefined ? checkpointForm.latitude : ''}
                  onChange={(e) => setCheckpointForm({ ...checkpointForm, latitude: parseFloat(e.target.value) })}
                />
                <Input
                  label="Longitude"
                  type="number"
                  step="0.0001"
                  value={checkpointForm.longitude !== undefined ? checkpointForm.longitude : ''}
                  onChange={(e) => setCheckpointForm({ ...checkpointForm, longitude: parseFloat(e.target.value) })}
                />
              </div>

              <Input
                label="Telemetry / Event Description"
                placeholder="e.g. Scanned through sorting portal, battery 92%"
                value={checkpointForm.description || ''}
                onChange={(e) => setCheckpointForm({ ...checkpointForm, description: e.target.value })}
              />

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <Button variant="secondary" type="button" onClick={() => setIsCheckpointModalOpen(false)}>
                  Cancel
                </Button>
                <Button variant="primary" type="submit" isLoading={addCheckpointMutation.isPending}>
                  Record Checkpoint
                </Button>
              </div>
            </form>
          </Modal>

          {/* Edit ETA Modal */}
          <Modal
            isOpen={isEtaModalOpen}
            onClose={() => setIsEtaModalOpen(false)}
            title="Adjust Estimated Delivery Time (ETA)"
            description={`Update promised arrival window for ${activeTracking.trackingNumber}.`}
            maxWidth="sm"
          >
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (etaInput) {
                  updateEtaMutation.mutate(new Date(etaInput).toISOString());
                }
              }}
              className="space-y-4 pt-2"
            >
              <Input
                label="Estimated Arrival Timestamp"
                type="datetime-local"
                value={etaInput}
                onChange={(e) => setEtaInput(e.target.value)}
                required
              />

              <div className="flex justify-end gap-2 pt-2">
                <Button variant="secondary" type="button" onClick={() => setIsEtaModalOpen(false)}>
                  Cancel
                </Button>
                <Button variant="primary" type="submit" isLoading={updateEtaMutation.isPending}>
                  Update ETA
                </Button>
              </div>
            </form>
          </Modal>
        </>
      )}
    </div>
  );
};
