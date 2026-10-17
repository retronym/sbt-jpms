package alpha.internal
object ImplTest {
  def main(args: Array[String]): Unit = {
    assert(Impl.greeting == "hello from alpha")
    println("ImplTest ran in " + getClass.getModule)
  }
}
