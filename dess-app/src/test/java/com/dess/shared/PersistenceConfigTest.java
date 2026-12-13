package com.dess.shared;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.dess.academic.infrastructure.AcademicProgramEntity;
import com.dess.academic.infrastructure.CourseEntity;
import com.dess.academic.infrastructure.PeriodEntity;
import com.dess.academic.infrastructure.StudentGroupEntity;
import com.dess.assessment.infrastructure.AssessmentEntity;
import com.dess.scheduling.infrastructure.persistence.entity.RoomEntity;
import jakarta.persistence.Cacheable;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Verifies the Jakarta Persistence configuration of the application.
 *
 * <p>The persistence unit must use the WildFly datasource and must leave all schema changes to
 * Flyway.</p>
 */
class PersistenceConfigTest
{
    private static final String PERSISTENCE_NAMESPACE = "https://jakarta.ee/xml/ns/persistence";

    private static final Path PERSISTENCE_XML = Path.of(
            "src", "main", "resources", "META-INF", "persistence.xml");

    @Test
    void persistenceUnitUsesDessDatasourceAndDisablesSchemaGeneration() throws Exception
    {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document document = factory.newDocumentBuilder().parse(PERSISTENCE_XML.toFile());

        NodeList units = document.getElementsByTagNameNS(PERSISTENCE_NAMESPACE, "persistence-unit");
        assertEquals(1, units.getLength());

        Element unit = (Element) units.item(0);
        assertEquals("dessPU", unit.getAttribute("name"));
        assertEquals("JTA", unit.getAttribute("transaction-type"));
        assertEquals("java:/jdbc/DessDS", textOf(unit, "jta-data-source"));
        assertEquals("org.hibernate.jpa.HibernatePersistenceProvider", textOf(unit, "provider"));
        assertEquals("none", propertyValue(unit, "hibernate.hbm2ddl.auto"));
        assertEquals("none", propertyValue(unit, "jakarta.persistence.schema-generation.database.action"));
        assertEquals("ENABLE_SELECTIVE", textOf(unit, "shared-cache-mode"));
        assertEquals("true", propertyValue(unit, "hibernate.cache.use_second_level_cache"));
        assertEquals("true", propertyValue(unit, "hibernate.cache.use_query_cache"));
        assertEquals("java:jboss/infinispan/container/hibernate",
                propertyValue(unit, "hibernate.cache.infinispan.cachemanager"));
        assertEquals("read-write",
                propertyValue(unit, "hibernate.cache.default_cache_concurrency_strategy"));
    }

    @Test
    void referenceEntitiesOptIntoTheSecondLevelCache()
    {
        List<Class<?>> entities = List.of(
                PeriodEntity.class,
                CourseEntity.class,
                AcademicProgramEntity.class,
                StudentGroupEntity.class,
                AssessmentEntity.class,
                RoomEntity.class);

        for (Class<?> entity : entities)
        {
            assertTrue(entity.isAnnotationPresent(Cacheable.class),
                    entity.getName() + " must be @Cacheable");
        }
    }

    private static String textOf(Element parent, String localName)
    {
        NodeList nodes = parent.getElementsByTagNameNS(PERSISTENCE_NAMESPACE, localName);

        return nodes.getLength() == 0 ? null : nodes.item(0).getTextContent().trim();
    }

    private static String propertyValue(Element unit, String name)
    {
        NodeList properties = unit.getElementsByTagNameNS(PERSISTENCE_NAMESPACE, "property");

        for (int index = 0; index < properties.getLength(); index++)
        {
            Element property = (Element) properties.item(index);

            if (name.equals(property.getAttribute("name")))
            {
                return property.getAttribute("value");
            }
        }

        return null;
    }
}
