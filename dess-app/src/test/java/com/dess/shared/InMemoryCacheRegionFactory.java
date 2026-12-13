package com.dess.shared;

import org.hibernate.boot.spi.SessionFactoryOptions;
import org.hibernate.cache.cfg.spi.DomainDataRegionBuildingContext;
import org.hibernate.cache.cfg.spi.DomainDataRegionConfig;
import org.hibernate.cache.spi.support.DomainDataStorageAccess;
import org.hibernate.cache.spi.support.RegionFactoryTemplate;
import org.hibernate.cache.spi.support.StorageAccess;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.engine.spi.SharedSessionContractImplementor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * @brief In-memory second-level cache used by the container tests.
 *
 * <p>Production uses the Infinispan region factory supplied by WildFly. Container
 * tests run on plain Hibernate, so they need a region factory to observe entity
 * and query caching without an application server. This class lives in test
 * sources and must never be referenced by production code.</p>
 */
public class InMemoryCacheRegionFactory extends RegionFactoryTemplate
{
    @Override
    protected void prepareForUse(SessionFactoryOptions settings, Map<String, Object> configValues)
    {
    }

    @Override
    protected void releaseFromUse()
    {
    }

    @Override
    protected DomainDataStorageAccess createDomainDataStorageAccess(
            DomainDataRegionConfig regionConfig, DomainDataRegionBuildingContext buildingContext)
    {
        return new MapStorage();
    }

    @Override
    protected StorageAccess createQueryResultsRegionStorageAccess(
            String regionName, SessionFactoryImplementor sessionFactory)
    {
        return new MapStorage();
    }

    @Override
    protected StorageAccess createTimestampsRegionStorageAccess(
            String regionName, SessionFactoryImplementor sessionFactory)
    {
        return new MapStorage();
    }

    private static final class MapStorage implements DomainDataStorageAccess
    {
        private final ConcurrentMap<Object, Object> data = new ConcurrentHashMap<>();

        @Override
        public Object getFromCache(Object key, SharedSessionContractImplementor session)
        {
            return data.get(key);
        }

        @Override
        public void putIntoCache(Object key, Object value,
                                 SharedSessionContractImplementor session)
        {
            data.put(key, value);
        }

        @Override
        public boolean contains(Object key)
        {
            return data.containsKey(key);
        }

        @Override
        public void evictData()
        {
            data.clear();
        }

        @Override
        public void evictData(Object key)
        {
            data.remove(key);
        }

        @Override
        public void release()
        {
            data.clear();
        }
    }
}
