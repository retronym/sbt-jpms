package clinic.billing.pricing

import clinic.model.Money

trait Priced {
  def amount: Money
}

object PriceList {
  private val fees = Map("checkup" -> Money(4500), "vaccination" -> Money(3000), "surgery" -> Money(42000))
  def fee(reason: String): Money = fees.getOrElse(reason, Money(6000))
}
