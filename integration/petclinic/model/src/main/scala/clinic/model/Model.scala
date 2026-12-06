package clinic.model

import java.time.LocalDate

final case class Pet(name: String, species: String)
final case class Owner(name: String, pets: List[Pet])
final case class Visit(owner: Owner, pet: Pet, vet: String, day: LocalDate, reason: String)

final case class Money(cents: Long) {
  def +(that: Money): Money = Money(cents + that.cents)
  override def toString: String = f"$$${cents / 100}%d.${cents % 100}%02d"
}
