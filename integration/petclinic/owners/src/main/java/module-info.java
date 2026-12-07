module clinic.owners {
  requires transitive clinic.model;
  exports clinic.owners;
  exports clinic.owners.spi to clinic.visits;
}
