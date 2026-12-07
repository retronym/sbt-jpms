package clinic.owners.internal

import clinic.model.Pet

// A whitebox test: compiled and run as part of module clinic.owners, so it sees the package the module does not export.
class InMemoryOwnersSuite extends munit.FunSuite {
  test("owners are found whatever the case of the name") {
    val owners = new InMemoryOwners
    owners.register("Jean Coleman", Pet("Samantha", "cat"))
    assertEquals(owners.find(" jean coleman").map(_.pets.map(_.name)), Some(List("Samantha")))
    assertEquals(InMemoryOwners.key(" A b "), "a b")
  }
  test("the test runs inside the module") {
    assertEquals(getClass.getModule.getName, "clinic.owners")
  }
}
