package clinic.visits

import java.time.LocalDate

import clinic.model.Visit
import clinic.owners.OwnerDirectory
import clinic.owners.spi.VisitLog
import clinic.vets.VetRoster

class VisitBooking(owners: OwnerDirectory, roster: VetRoster) {
  private val log = VisitLog.of(owners)

  def book(ownerName: String, petName: String, day: LocalDate, reason: String): Visit = {
    val owner = owners.find(ownerName).getOrElse(throw new NoSuchElementException(s"no owner $ownerName"))
    val pet = owner.pets.find(_.name == petName).getOrElse(throw new NoSuchElementException(s"$ownerName has no pet $petName"))
    val visit = Visit(owner, pet, roster.assign(pet.species).name, day, reason)
    log.record(visit)
    visit
  }

  def history(ownerName: String): List[Visit] = owners.find(ownerName).toList.flatMap(log.history)
}
