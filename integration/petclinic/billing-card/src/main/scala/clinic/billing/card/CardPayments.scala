package clinic.billing.card

import clinic.billing.PaymentProvider
import clinic.model.Money

class CardPayments extends PaymentProvider {
  def name: String = "card"
  def pay(amount: Money): String = s"CARD-${amount.cents}"
}
