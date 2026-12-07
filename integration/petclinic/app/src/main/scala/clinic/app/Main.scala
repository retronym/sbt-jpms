package clinic.app

import java.time.LocalDate

import clinic.billing.Billing
import clinic.model.Pet
import clinic.owners.Owners
import clinic.reporting.Reports
import clinic.vets.{Vet, VetRoster}
import clinic.visits.VisitBooking

import scala.jdk.CollectionConverters._

object Main {
  def main(args: Array[String]): Unit = {
    val owners = Owners.inMemory()
    owners.register("Jean Coleman", Pet("Samantha", "cat"), Pet("Max", "dog"))
    owners.register("George Franklin", Pet("Leo", "cat"))
    val booking = new VisitBooking(owners, new VetRoster(List(new Vet("Helen Leary", "dog"), new Vet("Linda Douglas", "cat")).asJava))

    val day = LocalDate.of(2026, 12, 7)
    val receipts = List(
      Billing.charge(booking.book("Jean Coleman", "Samantha", day, "checkup"), "card"),
      Billing.charge(booking.book("Jean Coleman", "Max", day, "vaccination"), "invoice"),
      Billing.charge(booking.book("George Franklin", "Leo", day, "surgery"), "card"))

    println("payment providers: " + Billing.providers.mkString(", "))
    receipts.foreach(receipt => println(Reports.invoice(receipt)))
    println("label: " + Reports.label(Pet("Leo", "cat")).getOrElse("no label printer"))
    println("modules: " + getClass.getModule.getLayer.modules.asScala.map(_.getName).filter(n => n.startsWith("clinic.") || n.startsWith("scala.")).toList.sorted.mkString(", "))
  }
}
