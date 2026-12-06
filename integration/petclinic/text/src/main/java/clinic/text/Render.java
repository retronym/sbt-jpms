package clinic.text;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.StringJoiner;

/** Prints an object's fields by reflection, the way a JSON or ORM library would read them. */
public final class Render {
  private Render() {}

  public static String row(Object value) {
    StringJoiner row = new StringJoiner(" | ");
    for (Field field : value.getClass().getDeclaredFields()) {
      if (Modifier.isStatic(field.getModifiers())) continue;
      try {
        field.setAccessible(true);
        row.add(field.getName() + ": " + field.get(value));
      } catch (IllegalAccessException e) {
        throw new IllegalStateException(e);
      }
    }
    return row.toString();
  }
}
