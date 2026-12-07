// error: package clinic.billing.pricing is declared in module clinic.billing, which does not export it to module clinic.app
package clinic.app

import clinic.billing.{Receipt, Refund}

object LeakedSupertype {
  // The element type is inferred as clinic.billing.pricing.Priced, which clinic.billing exports to clinic.reporting only.
  def total(receipt: Receipt, refund: Refund) = List(receipt, refund).map(_.amount)
}
