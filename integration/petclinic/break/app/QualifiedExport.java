// error: package clinic.owners.spi is declared in module clinic.owners, which does not export it to module clinic.app
package clinic.app;

class QualifiedExportJ {
  Object log(clinic.owners.OwnerDirectory owners) { return clinic.owners.spi.VisitLog.of(owners); }
}
