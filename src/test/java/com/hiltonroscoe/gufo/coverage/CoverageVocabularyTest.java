package com.hiltonroscoe.gufo.coverage;

import org.junit.jupiter.api.Test;
import org.semanticweb.HermiT.ReasonerFactory;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.AxiomType;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLAnnotationProperty;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataProperty;
import org.semanticweb.owlapi.model.OWLDatatype;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.profiles.OWL2DLProfile;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageVocabularyTest {

    private static final String NS = "https://hiltonroscoe.com/ns/gufo/coverage#";
    private static final Path SOURCE = Path.of("ontology/gufo-coverage.ttl");
    private static final String CLOSED_STATUS =
            "The closed set is encoded, shacl-encoded, term-encoded, regex-encoded, not-applicable, and recorded.";

    @Test
    void vocabularyIsOwl2DlWithTheManifestAndRegistryTerms() throws Exception {
        OWLOntology ontology = load(SOURCE);

        assertEquals(NS, ontology.getOntologyID().getOntologyIRI().orElseThrow().toString());
        assertTrue(ontology.getDirectImportsDocuments().isEmpty());
        assertTrue(ontology.getIndividualsInSignature().isEmpty());
        assertEquals(0, ontology.getAxiomCount(AxiomType.CLASS_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.OBJECT_PROPERTY_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.DATA_PROPERTY_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.SUBCLASS_OF));
        assertTrue(ontology.getObjectPropertiesInSignature().isEmpty());

        var profile = new OWL2DLProfile().checkOntology(ontology).getViolations().stream()
                .map(Object::toString)
                .toList();
        assertTrue(profile.isEmpty(), String.join("\n", profile));

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertTrue(reasoner.isConsistent());
            var unsatisfiable = reasoner.getUnsatisfiableClasses().getEntities().stream()
                    .filter(c -> !c.isOWLNothing())
                    .map(c -> c.getIRI().toString())
                    .toList();
            assertTrue(unsatisfiable.isEmpty(), unsatisfiable.toString());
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

        var dataFactory = ontology.getOWLOntologyManager().getOWLDataFactory();
        OWLClass clause = dataFactory.getOWLClass(IRI.create(NS + "Clause"));
        OWLClass coverage = dataFactory.getOWLClass(IRI.create(NS + "ClauseCoverage"));
        assertTrue(ontology.getDisjointClassesAxioms(clause).stream()
                .anyMatch(axiom -> axiom.contains(coverage)));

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
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
        OWLOntology fromClasspath = manager.loadOntologyFromOntologyDocument(
                new java.io.ByteArrayInputStream(packaged));
        assertEquals(
                ontology.getOntologyID().getOntologyIRI().orElseThrow(),
                fromClasspath.getOntologyID().getOntologyIRI().orElseThrow());
        assertEquals(ontology.getAxiomCount(), fromClasspath.getAxiomCount());
    }

    private static OWLOntology load(Path path) throws Exception {
        return OWLManager.createOWLOntologyManager().loadOntologyFromOntologyDocument(path.toFile());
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
