module clinic.visits {
  requires transitive clinic.model;
  requires transitive clinic.owners;
  requires transitive clinic.vets;
  exports clinic.visits;
}
