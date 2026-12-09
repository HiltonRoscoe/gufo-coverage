package com.hiltonroscoe.gufo.coverage;

import org.junit.jupiter.api.Test;
import org.semanticweb.HermiT.ReasonerFactory;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.AxiomType;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLAnnotationProperty;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLClassAssertionAxiom;
import org.semanticweb.owlapi.model.OWLDataProperty;
import org.semanticweb.owlapi.model.OWLDatatype;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyIRIMapper;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.OWLSubClassOfAxiom;
import org.semanticweb.owlapi.profiles.OWL2DLProfile;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageVocabularyTest {

    private static final String NS = "https://hiltonroscoe.com/ns/gufo/coverage#";
    private static final String GUFO_DOCUMENT = "http://purl.org/nemo/gufo";
    private static final String GUFO = "http://purl.org/nemo/gufo#";
    private static final String GUFO_LICENSE = "https://creativecommons.org/licenses/by/4.0/legalcode";
    private static final String GUFO_RESOURCE = "/com/hiltonroscoe/gufo/harness/gufo.ttl";
    private static final Path HARNESS_GUFO = Path.of(
            "core", "src", "main", "resources", "com", "hiltonroscoe", "gufo", "harness", "gufo.ttl");
    private static final IRI ABSTRACT_INDIVIDUAL = IRI.create(GUFO + "AbstractIndividual");
    private static final IRI ABSTRACT_INDIVIDUAL_TYPE = IRI.create(GUFO + "AbstractIndividualType");
    private static final Path SOURCE = Path.of("ontology/gufo-coverage.ttl");
    private static Path packagedGufoPath;
    private static final String CLOSED_STATUS =
            "The closed set is encoded, shacl-encoded, term-encoded, regex-encoded, not-applicable, and recorded.";

    @Test
    void vocabularyIsOwl2DlWithTheManifestAndRegistryTerms() throws Exception {
        OWLOntology ontology = load(SOURCE);

        assertEquals(NS, ontology.getOntologyID().getOntologyIRI().orElseThrow().toString());
        assertEquals(Set.of(IRI.create(GUFO)), ontology.getDirectImportsDocuments());
        assertGufoLoadedFromPackagedFile(ontology);
        assertEquals(
                Set.of(NS + "Clause", NS + "ClauseCoverage"),
                ontology.getIndividualsInSignature().stream()
                        .map(individual -> individual.getIRI().toString())
                        .collect(Collectors.toCollection(TreeSet::new)));
        assertEquals(0, ontology.getAxiomCount(AxiomType.OBJECT_PROPERTY_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.DATA_PROPERTY_ASSERTION));
        assertEquals(2, ontology.getAxiomCount(AxiomType.SUBCLASS_OF));
        assertTrue(ontology.getObjectPropertiesInSignature().isEmpty());

        var profile = new OWL2DLProfile().checkOntology(ontology).getViolations().stream()
                .map(Object::toString)
                .toList();
        assertTrue(profile.isEmpty(), String.join("\n", profile));

        var dataFactory = ontology.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertTrue(reasoner.isConsistent());
            var unsatisfiable = reasoner.getUnsatisfiableClasses().getEntities().stream()
                    .filter(c -> !c.isOWLNothing())
                    .map(c -> c.getIRI().toString())
                    .toList();
            assertTrue(unsatisfiable.isEmpty(), unsatisfiable.toString());
            OWLClass abstractIndividual = dataFactory.getOWLClass(ABSTRACT_INDIVIDUAL);
            OWLClass individual = dataFactory.getOWLClass(IRI.create(GUFO + "Individual"));
            assertTrue(reasoner.getSuperClasses(abstractIndividual, true).containsEntity(individual));
        } finally {
            reasoner.dispose();
        }

        assertEquals(Set.of("Clause", "ClauseCoverage"), locals(ontology.getClassesInSignature()));
        assertEquals(Set.of(
                "clauseNumber", "clauseTitle", "parentClause", "owningPhase", "status",
                "addressedBy", "shaclValidatedBy", "termEncodedBy", "regexEncodedBy",
                "nonAxiomatizationRationale"), locals(ontology.getAnnotationPropertiesInSignature()));
        assertEquals(Set.of("isNormative", "isLeaf", "numericLimit"),
                locals(ontology.getDataPropertiesInSignature()));

        OWLClass clause = dataFactory.getOWLClass(IRI.create(NS + "Clause"));
        OWLClass coverage = dataFactory.getOWLClass(IRI.create(NS + "ClauseCoverage"));
        assertTrue(ontology.getDisjointClassesAxioms(clause).stream()
                .anyMatch(axiom -> axiom.contains(coverage)));
        assertAbstractIndividual(ontology, clause);
        assertAbstractIndividual(ontology, coverage);

        OWLAnnotationProperty clauseNumber =
                dataFactory.getOWLAnnotationProperty(IRI.create(NS + "clauseNumber"));
        assertTrue(ontology.getAnnotationPropertyDomainAxioms(clauseNumber).isEmpty());
        OWLAnnotationProperty status = dataFactory.getOWLAnnotationProperty(IRI.create(NS + "status"));
        assertTrue(ontology.getAnnotationPropertyRangeAxioms(status).isEmpty());
        assertTrue(comment(ontology, status.getIRI()).contains(CLOSED_STATUS));

        OWLDatatype bool = dataFactory.getBooleanOWLDatatype();
        for (String local : Set.of("isNormative", "isLeaf", "numericLimit")) {
            OWLDataProperty property = dataFactory.getOWLDataProperty(IRI.create(NS + local));
            assertTrue(ontology.getDataPropertyRangeAxioms(property).stream()
                    .anyMatch(axiom -> axiom.getRange().equals(bool)), local);
        }
    }

    @Test
    void packagedCopyMatchesTheSourceFile() throws Exception {
        byte[] source = Files.readAllBytes(SOURCE);
        byte[] packaged;
        try (InputStream in = CoverageVocabularyTest.class.getResourceAsStream(
                "/com/hiltonroscoe/gufo/coverage/gufo-coverage.ttl")) {
            assertNotNull(in);
            packaged = in.readAllBytes();
        }
        assertArrayEquals(source, packaged);

        OWLOntology ontology = load(SOURCE);
        OWLOntologyManager manager = mappedManager();
        OWLOntology fromClasspath = manager.loadOntologyFromOntologyDocument(
                new java.io.ByteArrayInputStream(packaged));
        assertEquals(
                ontology.getOntologyID().getOntologyIRI().orElseThrow(),
                fromClasspath.getOntologyID().getOntologyIRI().orElseThrow());
        assertEquals(ontology.getAxiomCount(), fromClasspath.getAxiomCount());
        assertEquals(Set.of(IRI.create(GUFO)), fromClasspath.getDirectImportsDocuments());
        assertGufoLoadedFromPackagedFile(ontology);
        assertGufoLoadedFromPackagedFile(fromClasspath);
    }

    private static void assertAbstractIndividual(OWLOntology ontology, OWLClass cls) {
        assertTrue(ontology.getSubClassAxiomsForSubClass(cls).stream()
                .map(OWLSubClassOfAxiom::getSuperClass)
                .anyMatch(parent -> parent.isOWLClass()
                        && ABSTRACT_INDIVIDUAL.equals(parent.asOWLClass().getIRI())),
                cls.getIRI().toString());
        OWLNamedIndividual pun = ontology.getOWLOntologyManager().getOWLDataFactory()
                .getOWLNamedIndividual(cls.getIRI());
        var stereotypes = ontology.getClassAssertionAxioms(pun).stream()
                .map(OWLClassAssertionAxiom::getClassExpression)
                .filter(expression -> expression.isOWLClass())
                .map(expression -> expression.asOWLClass().getIRI())
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of(ABSTRACT_INDIVIDUAL_TYPE), stereotypes, cls.getIRI().toString());
    }

    private static OWLOntology load(Path path) throws Exception {
        return mappedManager().loadOntologyFromOntologyDocument(path.toFile());
    }

    /**
     * The import IRI stays {@code http://purl.org/nemo/gufo#}. OWL API then
     * asks for the fragment-less document URL {@code http://purl.org/nemo/gufo}.
     * Both resolve to the gUFO file packaged in gufo-harness.
     */
    private static OWLOntologyManager mappedManager() throws Exception {
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
        IRI document = IRI.create(packagedGufo().toUri());
        OWLOntologyIRIMapper mapper = iri -> {
            String value = iri.getIRIString();
            if (GUFO_DOCUMENT.equals(value) || GUFO.equals(value)) {
                return document;
            }
            return null;
        };
        manager.getIRIMappers().add(mapper);
        return manager;
    }

    private static void assertGufoLoadedFromPackagedFile(OWLOntology ontology) throws Exception {
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        IRI expected = IRI.create(packagedGufo().toUri());
        for (String iri : new String[] {GUFO_DOCUMENT, GUFO}) {
            IRI mapped = null;
            for (OWLOntologyIRIMapper mapper : manager.getIRIMappers()) {
                mapped = mapper.getDocumentIRI(IRI.create(iri));
                if (mapped != null) {
                    break;
                }
            }
            assertEquals(expected, mapped, iri);
        }
        OWLOntology gufo = manager.getImports(ontology).stream()
                .filter(imported -> GUFO.equals(
                        imported.getOntologyID().getOntologyIRI().orElseThrow().toString()))
                .findFirst()
                .orElseThrow();
        IRI document = manager.getOntologyDocumentIRI(gufo);
        assertEquals("file", document.getScheme(), document.toString());
        assertFalse(document.getIRIString().contains("purl.org"), document.toString());
        assertEquals(
                packagedGufo().toAbsolutePath().normalize(),
                Path.of(document.toURI()).toAbsolutePath().normalize());
    }

    private static Path packagedGufo() throws Exception {
        if (packagedGufoPath == null) {
            packagedGufoPath = locatePackagedGufo();
            String text = Files.readString(packagedGufoPath);
            assertTrue(text.contains("CC BY 4.0"), packagedGufoPath.toString());
            assertTrue(text.contains(GUFO_LICENSE), packagedGufoPath.toString());
        }
        return packagedGufoPath;
    }

    /**
     * Prefer a sibling or {@code upstream/gufo-harness} checkout of
     * {@code core/src/main/resources/com/hiltonroscoe/gufo/harness/gufo.ttl}.
     * gufo-harness already depends on this artifact. The standalone gate
     * uses the same bytes from the test classpath.
     */
    private static Path locatePackagedGufo() throws Exception {
        Path cwd = Path.of("").toAbsolutePath();
        Path[] roots = {
            cwd.resolve(Path.of("..", "gufo-harness")),
            cwd.resolve(Path.of("upstream", "gufo-harness"))
        };
        for (Path root : roots) {
            Path candidate = root.resolve(HARNESS_GUFO).normalize();
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        URL resource = CoverageVocabularyTest.class.getResource(GUFO_RESOURCE);
        if (resource == null) {
            throw new IllegalStateException(
                    "gUFO document is missing from gufo-harness " + HARNESS_GUFO
                            + " and from the classpath at " + GUFO_RESOURCE);
        }
        if ("file".equals(resource.getProtocol())) {
            return Path.of(resource.toURI());
        }
        Path copy = Files.createTempFile("gufo-", ".ttl");
        copy.toFile().deleteOnExit();
        try (InputStream in = resource.openStream()) {
            Files.copy(in, copy, StandardCopyOption.REPLACE_EXISTING);
        }
        return copy;
    }

    private static Set<String> locals(Set<? extends OWLEntity> entities) {
        return entities.stream()
                .map(entity -> entity.getIRI().toString())
                .filter(iri -> iri.startsWith(NS))
                .map(iri -> iri.substring(NS.length()))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String comment(OWLOntology ontology, IRI subject) {
        return ontology.getAnnotationAssertionAxioms(subject).stream()
                .filter(axiom -> axiom.getProperty().isComment())
                .map(axiom -> axiom.getValue().asLiteral().orElseThrow().getLiteral())
                .collect(Collectors.joining("\n"));
    }
}
