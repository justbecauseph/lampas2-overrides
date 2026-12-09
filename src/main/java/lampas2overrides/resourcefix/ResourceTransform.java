package lampas2overrides.resourcefix;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Immutable rule for virtually transforming a mod resource across any installed version of the target mod.
 *
 * @param modId          The Fabric mod ID owning the target resource.
 * @param resourcePath   The normalized relative archive path of the resource.
 * @param auditedVersion The upstream mod version the transform was audited on (for logging and manifest records only; not a gate).
 * @param transform      Pure byte transformation applied to the upstream resource bytes.
 */
public record ResourceTransform(
	String modId,
	String resourcePath,
	String auditedVersion,
	UnaryOperator<byte[]> transform
) {
	public ResourceTransform {
		Objects.requireNonNull(modId, "modId");
		Objects.requireNonNull(resourcePath, "resourcePath");
		Objects.requireNonNull(auditedVersion, "auditedVersion");
		Objects.requireNonNull(transform, "transform");
	}
}
