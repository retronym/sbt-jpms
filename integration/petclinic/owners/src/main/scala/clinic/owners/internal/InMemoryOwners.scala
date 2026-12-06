package clinic.owners.internal

import clinic.model.{Owner, Pet, Visit}
import clinic.owners.OwnerDirectory
import clinic.owners.spi.VisitLog

import scala.collection.mutable

class InMemoryOwners extends OwnerDirectory with VisitLog {
  private val owners = mutable.LinkedHashMap.empty[String, Owner]
  private val visits = mutable.ListBuffer.empty[Visit]

  def register(name: String, pets: Pet*): Owner = {
    val owner = Owner(name, pets.toList)
    owners(InMemoryOwners.key(name)) = owner
    owner
  }
  def find(name: String): Option[Owner] = owners.get(InMemoryOwners.key(name))
  def all: List[Owner] = owners.values.toList

  def record(visit: Visit): Unit = visits += visit
  def history(owner: Owner): List[Visit] = visits.filter(_.owner == owner).toList
}

object InMemoryOwners {
  def key(name: String): String = name.trim.toLowerCase
}
