drop policy if exists "Customers delete unsubmitted payment proof uploads" on storage.objects;
create policy "Customers delete unsubmitted payment proof uploads"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'payment-proofs'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and not exists (
      select 1
      from public.payment_proofs p
      where p.object_path = name
    )
    and not exists (
      select 1
      from public.billing_proposals p
      where p.proof_object_path = name
    )
    and not exists (
      select 1
      from public.invoice_payments p
      where p.receipt_object_path = name
    )
  );