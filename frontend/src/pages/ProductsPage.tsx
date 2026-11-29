import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Plus, Package, Edit, Trash2, RefreshCw } from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { ConfirmDialog } from '@/components/ui/ConfirmDialog';
import { productService, Product } from '@/services/productService';
import { toast } from 'sonner';

export const ProductsPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState('');
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Product | null>(null);

  // Form State
  const [formData, setFormData] = useState({
    sku: '',
    name: '',
    description: '',
    weight: '',
    dimensions: '',
  });

  // Fetch Real Products from Database via React Query
  const { data: products = [], isLoading, isRefetching, refetch } = useQuery<Product[]>({
    queryKey: ['products'],
    queryFn: () => productService.getAll(),
    staleTime: 30000,
  });

  // Create Product Mutation
  const createMutation = useMutation({
    mutationFn: (newProd: Omit<Product, 'id'>) => productService.create(newProd),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['products'] });
      toast.success('Product Created', {
        description: `SKU ${created.sku} (${created.name}) saved in catalogue.`,
      });
      setIsCreateModalOpen(false);
      resetForm();
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to create product in database.';
      toast.error('Product Creation Failed', { description: msg });
    },
  });

  // Update Product Mutation
  const updateMutation = useMutation({
    mutationFn: ({ id, data }: { id: number; data: Partial<Product> }) =>
      productService.update(id, data),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['products'] });
      toast.success('Product Updated', {
        description: `SKU ${updated.sku} changes have been persisted.`,
      });
      setEditingProduct(null);
      resetForm();
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to update product in database.';
      toast.error('Product Update Failed', { description: msg });
    },
  });

  // Delete Product Mutation
  const deleteMutation = useMutation({
    mutationFn: (id: number) => productService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['products'] });
      toast.success('Product Removed', {
        description: `Product ${deleteTarget?.sku} was removed from catalogue.`,
      });
      setDeleteTarget(null);
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to delete product from database.';
      toast.error('Deletion Failed', { description: msg });
      setDeleteTarget(null);
    },
  });

  const resetForm = () => {
    setFormData({ sku: '', name: '', description: '', weight: '', dimensions: '' });
  };

  const handleOpenCreate = () => {
    resetForm();
    setEditingProduct(null);
    setIsCreateModalOpen(true);
  };

  const handleOpenEdit = (p: Product) => {
    setEditingProduct(p);
    setFormData({
      sku: p.sku,
      name: p.name,
      description: p.description || '',
      weight: p.weight?.toString() || '',
      dimensions: p.dimensions || '',
    });
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.sku || !formData.name) {
      toast.error('Validation Error', { description: 'SKU code and product name are mandatory.' });
      return;
    }

    if (editingProduct && editingProduct.id) {
      updateMutation.mutate({
        id: editingProduct.id,
        data: {
          name: formData.name,
          description: formData.description,
          weight: parseFloat(formData.weight) || 0,
          dimensions: formData.dimensions,
        },
      });
    } else {
      createMutation.mutate({
        sku: formData.sku.toUpperCase().trim(),
        name: formData.name.trim(),
        description: formData.description.trim(),
        weight: parseFloat(formData.weight) || 0,
        dimensions: formData.dimensions.trim(),
      });
    }
  };

  const filteredProducts = products.filter(
    (p) =>
      p.sku.toLowerCase().includes(search.toLowerCase()) ||
      p.name.toLowerCase().includes(search.toLowerCase()) ||
      (p.description && p.description.toLowerCase().includes(search.toLowerCase()))
  );

  const columns: Column<Product>[] = [
    {
      key: 'sku',
      header: 'SKU Code',
      render: (p) => (
        <span className="font-mono font-bold text-xs bg-slate-100 text-slate-800 px-2 py-0.5 rounded border border-slate-200">
          {p.sku}
        </span>
      ),
    },
    {
      key: 'name',
      header: 'Product Title',
      render: (p) => <span className="font-semibold text-slate-900">{p.name}</span>,
    },
    {
      key: 'description',
      header: 'Specification Preview',
      render: (p) => (
        <span className="text-slate-500 line-clamp-1 max-w-sm block">
          {p.description || <span className="italic text-slate-400">No specifications provided</span>}
        </span>
      ),
    },
    {
      key: 'weight',
      header: 'Tare Weight (kg)',
      align: 'right',
      render: (p) => (
        <span className="tabular-nums font-medium text-slate-700">
          {p.weight !== undefined && p.weight !== null ? `${Number(p.weight).toFixed(2)} kg` : '—'}
        </span>
      ),
    },
    {
      key: 'dimensions',
      header: 'Dimensions (LxWxH)',
      render: (p) => (
        <span className="font-mono text-xs text-slate-600 bg-slate-50 px-1.5 py-0.5 rounded">
          {p.dimensions || 'Standard'}
        </span>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (p) => (
        <div className="flex items-center justify-end gap-1">
          <Button
            variant="ghost"
            size="icon"
            onClick={() => handleOpenEdit(p)}
            className="h-7 w-7 text-slate-400 hover:text-indigo-600"
            title="Edit Specifications"
          >
            <Edit className="w-3.5 h-3.5" />
          </Button>
          <Button
            variant="ghost"
            size="icon"
            onClick={() => setDeleteTarget(p)}
            className="h-7 w-7 text-slate-400 hover:text-rose-600"
            title="Archive Product"
          >
            <Trash2 className="w-3.5 h-3.5" />
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner & Primary Action */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Product Catalog & Master Data</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Standard SKU specifications, tare weights, and volumetric packaging dimensions for automated dispatching.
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
            Sync Catalog
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={handleOpenCreate}
            leftIcon={<Plus className="w-3.5 h-3.5" />}
          >
            Add Product
          </Button>
        </div>
      </div>

      {/* Product List Table */}
      <DataTable
        columns={columns}
        data={filteredProducts}
        isLoading={isLoading}
        searchValue={search}
        onSearchChange={setSearch}
        searchPlaceholder="Filter products by SKU, name, or description..."
        emptyIcon={<Package className="w-6 h-6 text-slate-400" />}
        emptyTitle="No products match your search"
        emptyMessage="Register a new SKU or adjust your search filter to inspect catalogue items."
        pagination={{
          currentPage: 1,
          totalPages: Math.max(1, Math.ceil(filteredProducts.length / 10)),
          totalItems: filteredProducts.length,
          pageSize: 10,
          onPageChange: () => {},
        }}
      />

      {/* Add / Edit Product Modal */}
      <Modal
        isOpen={isCreateModalOpen || !!editingProduct}
        onClose={() => {
          setIsCreateModalOpen(false);
          setEditingProduct(null);
          resetForm();
        }}
        title={editingProduct ? `Edit Product: ${editingProduct.sku}` : 'Register New Catalog SKU'}
        description={
          editingProduct
            ? 'Update tare weight, name, or dimensions in master catalogue.'
            : 'Enter SKU code and cargo specifications for automated weight and volume estimation.'
        }
      >
        <form onSubmit={handleSubmit} className="space-y-4 pt-2">
          <Input
            label="SKU Code (Unique Stock Keeping Unit)"
            placeholder="e.g. PRD-LOG-100"
            value={formData.sku}
            disabled={!!editingProduct}
            onChange={(e) => setFormData({ ...formData, sku: e.target.value })}
            helperText={editingProduct ? 'SKU codes are immutable master keys.' : 'Must be unique across all inventory records.'}
            required
          />

          <Input
            label="Product Title / Name"
            placeholder="e.g. Industrial Barcode Scanner Reader"
            value={formData.name}
            onChange={(e) => setFormData({ ...formData, name: e.target.value })}
            required
          />

          <div className="space-y-1.5 text-left">
            <label className="block text-xs font-semibold text-slate-700">Specification Description</label>
            <textarea
              className="block w-full rounded-lg border border-slate-300 bg-white py-2 px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:outline-none focus:ring-2 focus:ring-indigo-600/20"
              rows={2}
              placeholder="Brief details regarding materials, fragility, or handling..."
              value={formData.description}
              onChange={(e) => setFormData({ ...formData, description: e.target.value })}
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Tare Weight (kg)"
              type="number"
              step="0.01"
              placeholder="0.00"
              value={formData.weight}
              onChange={(e) => setFormData({ ...formData, weight: e.target.value })}
            />
            <Input
              label="Dimensions (LxWxH)"
              placeholder="e.g. 30x20x15 cm"
              value={formData.dimensions}
              onChange={(e) => setFormData({ ...formData, dimensions: e.target.value })}
            />
          </div>

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button
              variant="secondary"
              type="button"
              onClick={() => {
                setIsCreateModalOpen(false);
                setEditingProduct(null);
                resetForm();
              }}
            >
              Cancel
            </Button>
            <Button
              variant="primary"
              type="submit"
              isLoading={createMutation.isPending || updateMutation.isPending}
            >
              {editingProduct ? 'Save Changes' : 'Register SKU'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Delete Confirmation Dialog */}
      <ConfirmDialog
        isOpen={!!deleteTarget}
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => {
          if (deleteTarget?.id) {
            deleteMutation.mutate(deleteTarget.id);
          }
        }}
        title="Delete Catalog Product?"
        message={`Are you sure you want to permanently remove SKU "${deleteTarget?.sku}" (${deleteTarget?.name}) from master data? Active orders with this product may be impacted.`}
        confirmText="Confirm Deletion"
        variant="danger"
        isLoading={deleteMutation.isPending}
      />
    </div>
  );
};
