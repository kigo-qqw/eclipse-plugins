package dev.kigo.eclipse.typehints.tests;

import static org.junit.jupiter.api.Assertions.fail;

import java.util.UUID;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jdt.core.IPackageFragment;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.launching.JavaRuntime;

/** A disposable Java 21 project in the test workspace. */
final class TestJavaProject implements AutoCloseable {
    private final IProject project;
    private final IPackageFragment pkg;

    TestJavaProject() throws CoreException {
        var root = ResourcesPlugin.getWorkspace().getRoot();
        project = root.getProject("type-hints-" + UUID.randomUUID());
        project.create(null);
        try {
            project.open(null);
            var description = project.getDescription();
            description.setNatureIds(new String[] {JavaCore.NATURE_ID});
            project.setDescription(description, null);
            var java = JavaCore.create(project);
            var options = java.getOptions(false);
            JavaCore.setComplianceOptions(JavaCore.VERSION_21, options);
            java.setOptions(options);
            var src = project.getFolder("src");
            src.create(true, true, null);
            java.setRawClasspath(new IClasspathEntry[] {
                    JavaCore.newSourceEntry(src.getFullPath()), JavaRuntime.getDefaultJREContainerEntry()
            }, project.getFullPath().append("bin"), null);
            pkg = java.getPackageFragmentRoot(src).createPackageFragment("example", true, null);
        } catch (CoreException | RuntimeException failure) {
            close();
            throw failure;
        }
    }

    ICompilationUnit create(String name, String source) throws CoreException {
        return pkg.createCompilationUnit(name, source, false, null);
    }

    void build() throws CoreException {
        project.build(IncrementalProjectBuilder.FULL_BUILD, null);
        for (var marker : project.findMarkers(IMarker.PROBLEM, true, IResource.DEPTH_INFINITE)) {
            if (marker.getAttribute(IMarker.SEVERITY, 0) == IMarker.SEVERITY_ERROR) {
                fail(marker.getResource().getName() + " " + marker.getAttribute(IMarker.MESSAGE));
            }
        }
    }

    @Override
    public void close() throws CoreException {
        project.delete(true, true, null);
    }
}
