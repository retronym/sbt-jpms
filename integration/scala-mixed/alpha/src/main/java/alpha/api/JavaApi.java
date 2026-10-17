package alpha.api;

// Java in module alpha that calls Scala in module alpha, so javac must see scalac's output as part of the module.
public class JavaApi {
  public static String fromJava() { return "java sees " + alpha.internal.Impl.greeting(); }
}
