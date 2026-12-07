package clinic.billing.invoice;

import clinic.billing.PaymentProvider;
import clinic.model.Money;

// A provider written in Java against a service interface written in Scala.
public class InvoicePayments implements PaymentProvider {
  public String name() { return "invoice"; }
  public String pay(Money amount) { return "INV-" + amount.cents(); }
}
