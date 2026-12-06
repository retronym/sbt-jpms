package clinic.acceptance

import java.time.LocalDate

import clinic.billing.Billing
import clinic.model.{Money, Pet}
import clinic.owners.Owners
import clinic.reporting.Reports
import clinic.vets.{Vet, VetRoster}
import clinic.visits.VisitBooking

import scala.jdk.CollectionConverters._

// A blackbox test: a module of its own, which sees only what the clinic's modules export.
object Check {
  def main(args: Array[String]): Unit = {
    val owners = Owners.inMemory()
    owners.register("Jean Coleman", Pet("Samantha", "cat"), Pet("Max", "dog"))
    val helen = new Vet("Helen Leary", "dog")
    val linda = new Vet("Linda Douglas", "cat")
    val roster = new VetRoster(List(helen, linda).asJava)
    val booking = new VisitBooking(owners, roster)
    val day = LocalDate.of(2026, 12, 7)

    val checkup = booking.book("jean coleman", "Samantha", day, "checkup")
    check("a cat goes to the cat vet", checkup.vet == "Linda Douglas")
    booking.book("Jean Coleman", "Max", day, "vaccination")
    check("the owner's history has both visits", booking.history("Jean Coleman").map(_.pet.name) == List("Samantha", "Max"))
    check("each vet has one visit", roster.visits(helen) == 1 && roster.visits(linda) == 1)

    check("both payment providers are bound", Billing.providers == List("card", "invoice"))
    val receipt = Billing.charge(checkup, "invoice")
    check("the invoice provider took the list price", receipt.amount == Money(4500) && receipt.reference == "INV-4500")
    check("the invoice row is rendered by reflection", Reports.invoice(receipt).contains("listPrice: $45.00"))

    check("clinic.labels is optional, and absent here", Reports.label(checkup.pet).isEmpty)
    check("the check runs in its own module", getClass.getModule.getName == "clinic.acceptance")
    println("acceptance checks passed")
  }

  private def check(what: String, ok: Boolean): Unit = {
    println((if (ok) "ok   " else "FAIL ") + what)
    if (!ok) sys.exit(1)
  }
}
