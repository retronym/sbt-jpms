package clinic.billing

import java.util.ServiceLoader

import clinic.billing.pricing.{PriceList, Priced}
import clinic.model.{Money, Visit}

import scala.jdk.CollectionConverters._

final case class Receipt(visit: Visit, amount: Money, paidWith: String, reference: String) extends Priced
final case class Refund(receipt: Receipt, amount: Money) extends Priced

object Billing {
  private def loaded: List[PaymentProvider] = ServiceLoader.load(classOf[PaymentProvider]).iterator.asScala.toList

  def providers: List[String] = loaded.map(_.name).sorted

  def charge(visit: Visit, payWith: String): Receipt = {
    val provider = loaded.find(_.name == payWith).getOrElse(throw new NoSuchElementException(s"no payment provider $payWith"))
    val fee = PriceList.fee(visit.reason)
    Receipt(visit, fee, provider.name, provider.pay(fee))
  }

  def refund(receipt: Receipt): Refund = Refund(receipt, receipt.amount)
}
