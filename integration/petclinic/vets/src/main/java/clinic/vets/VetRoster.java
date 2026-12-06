package clinic.vets;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hands each visit to the vet with the fewest so far, preferring one whose specialty is the pet's species. */
public final class VetRoster {
  private final Map<Vet, Integer> load = new LinkedHashMap<>();

  public VetRoster(List<Vet> vets) {
    for (Vet vet : vets) load.put(vet, 0);
  }

  public Vet assign(String species) {
    Vet vet = load.keySet().stream()
        .min(Comparator.<Vet>comparingInt(v -> v.specialty().equals(species) ? 0 : 1).thenComparingInt(load::get))
        .orElseThrow(() -> new IllegalStateException("no vets"));
    load.merge(vet, 1, Integer::sum);
    return vet;
  }

  public int visits(Vet vet) { return load.getOrDefault(vet, 0); }
}
