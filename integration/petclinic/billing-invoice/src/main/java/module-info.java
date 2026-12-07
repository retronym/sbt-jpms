module clinic.billing.invoice {
  requires clinic.billing;
  provides clinic.billing.PaymentProvider with clinic.billing.invoice.InvoicePayments;
}
