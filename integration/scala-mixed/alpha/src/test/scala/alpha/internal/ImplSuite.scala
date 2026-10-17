package alpha.internal

class ImplSuite extends munit.FunSuite {
  test("whitebox access to alpha.internal, from inside module alpha") {
    assertEquals(Impl.greeting, "hello from alpha")
    assertEquals(getClass.getModule.getName, "alpha")
  }
}
