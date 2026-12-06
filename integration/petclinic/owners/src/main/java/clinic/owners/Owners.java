package clinic.owners;

// Java in module clinic.owners that names a Scala class of the same module, in a package the module keeps to itself.
public final class Owners {
  private Owners() {}
  public static OwnerDirectory inMemory() { return new clinic.owners.internal.InMemoryOwners(); }
}
