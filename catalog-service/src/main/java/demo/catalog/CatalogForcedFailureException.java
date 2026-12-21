package demo.catalog;

public class CatalogForcedFailureException extends RuntimeException {

    public CatalogForcedFailureException(String instanceId) {
        super("Catalog instance " + instanceId + " is forced to fail");
    }
}
