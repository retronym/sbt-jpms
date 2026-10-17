package beta

object Main {
  def main(args: Array[String]): Unit = {
    println(new alpha.api.Api().hello)
    println("beta is in module: " + getClass.getModule)
    println("args: " + args.mkString("[", ", ", "]"))
  }
}
