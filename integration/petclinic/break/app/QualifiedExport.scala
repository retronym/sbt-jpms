// error: package clinic.owners.spi is declared in module clinic.owners, which does not export it to module clinic.app
package clinic.app

object QualifiedExport {
  def log(owners: clinic.owners.OwnerDirectory) = clinic.owners.spi.VisitLog.of(owners)
}
