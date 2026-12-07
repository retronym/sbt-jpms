package clinic.reporting

import clinic.billing.Receipt
import clinic.billing.pricing.PriceList
import clinic.model.Pet
import clinic.reporting.rows.InvoiceRow
import clinic.text.Render

object Reports {
  def invoice(receipt: Receipt): String = {
    val visit = receipt.visit
    Render.row(InvoiceRow(visit.owner.name, visit.pet.name, visit.vet, visit.reason, PriceList.fee(visit.reason).toString, s"${receipt.amount} by ${receipt.paidWith}"))
  }

  /** A cage label, when the label printer is installed. */
  def label(pet: Pet): Option[String] =
    if (getClass.getModule.getLayer.findModule("clinic.labels").isPresent) Some(Labels.of(pet)) else None

  // Kept apart so that clinic.labels is only linked when it is there.
  private object Labels {
    def of(pet: Pet): String = clinic.labels.LabelPrinter.label(s"${pet.name} (${pet.species})")
  }
}
