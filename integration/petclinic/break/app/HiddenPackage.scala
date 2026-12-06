// error: package clinic.owners.internal is declared in module clinic.owners, which does not export it
package clinic.app

object HiddenPackage {
  def owners = new clinic.owners.internal.InMemoryOwners
}
