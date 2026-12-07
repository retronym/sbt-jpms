// error: package clinic.billing.pricing is declared in module clinic.billing, which does not export it to module clinic.app
package clinic.app;

import clinic.billing.Receipt;
import clinic.billing.Refund;

class LeakedSupertypeJ {
  Object total(Receipt receipt, Refund refund, boolean first) {
    var entry = first ? receipt : refund;
    return entry.amount();
  }
}
