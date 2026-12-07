module clinic.billing.card {
  requires clinic.billing;
  provides clinic.billing.PaymentProvider with clinic.billing.card.CardPayments;
}
