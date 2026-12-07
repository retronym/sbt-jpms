package clinic.billing

import clinic.model.Money

/** A way to pay. Implementations are found with `ServiceLoader`. */
trait PaymentProvider {
  def name: String
  /** Takes the payment and returns the provider's reference for it. */
  def pay(amount: Money): String
}
