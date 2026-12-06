package clinic.owners

import clinic.model.{Owner, Pet}

trait OwnerDirectory {
  def register(name: String, pets: Pet*): Owner
  def find(name: String): Option[Owner]
  def all: List[Owner]
}
