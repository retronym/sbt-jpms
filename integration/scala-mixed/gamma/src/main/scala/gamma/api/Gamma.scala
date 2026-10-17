package gamma.api
class Gamma { def hello = new alpha.api.Api().hello + " via gamma " + gamma.internal.Hidden.x }
