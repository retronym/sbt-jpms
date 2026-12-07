// error: package clinic.owners.internal is declared in module clinic.owners, which does not export it
package clinic.app;

class HiddenPackageJ {
  Object owners() { return new clinic.owners.internal.InMemoryOwners(); }
}
