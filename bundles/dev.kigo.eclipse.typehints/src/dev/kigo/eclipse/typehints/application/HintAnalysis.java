package dev.kigo.eclipse.typehints.application;

import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;

import dev.kigo.eclipse.typehints.domain.TypeHint;

/** An analysis bound to one input. Runs in the background on a source snapshot. */
@FunctionalInterface
public interface HintAnalysis {
    List<TypeHint> collect(String source, IProgressMonitor monitor);
}
