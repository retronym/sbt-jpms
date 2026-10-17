package alpha.api

class Api {
  def hello: String = alpha.internal.Impl.greeting + " / " + JavaApi.fromJava()
}
