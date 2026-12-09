alter table public.invoice_payments
  add column receipt_object_path text;

create index invoice_payments_receipt_object_path_idx
  on public.invoice_payments (receipt_object_path)
  where receipt_object_path is not null;

update storage.buckets
set file_size_limit = 26214400,
    allowed_mime_types = null
where id in ('payment-proofs', 'billing-attachments');

create policy "Customers can read invoice payment receipts"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'payment-proofs'
    and exists (
      select 1
      from public.invoice_payments p
      join public.invoices i on i.id = p.invoice_id
      where p.receipt_object_path = name
        and i.customer_id = (select auth.uid())
    )
  );