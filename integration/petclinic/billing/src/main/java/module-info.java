module clinic.billing {
  requires transitive clinic.model;
  exports clinic.billing;
  exports clinic.billing.pricing to clinic.reporting;
  uses clinic.billing.PaymentProvider;
}
