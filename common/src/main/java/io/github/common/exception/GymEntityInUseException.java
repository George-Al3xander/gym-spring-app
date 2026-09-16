package io.github.common.exception;

public class GymEntityInUseException extends RuntimeException {

    public GymEntityInUseException(String entityName, String entityIdentifier,
                                   String referencedEntityName, String referencedEntityIdentifier) {
        super(String.format(
                "Cannot delete %s [%s] because it is referenced by %s [%s].",
                entityName,
                entityIdentifier,
                referencedEntityName,
                referencedEntityIdentifier
        ));
    }
}