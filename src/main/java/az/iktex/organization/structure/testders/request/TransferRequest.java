package az.iktex.organization.structure.testders.request;

public record TransferRequest(
        Long departmentId,
        Integer raisePercent
) {
}
