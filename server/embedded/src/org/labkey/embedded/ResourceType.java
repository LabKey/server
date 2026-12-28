/*
 * Copyright (c) 2024-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.labkey.embedded;

import org.apache.catalina.core.StandardContext;
import org.apache.tomcat.util.collections.CaseInsensitiveKeyMap;
import org.apache.tomcat.util.descriptor.web.ContextResource;
import org.labkey.bootstrap.ConfigException;
import org.labkey.embedded.LabKeyServer.PoolProperty;

import javax.sql.DataSource;
import java.util.Map;

public enum ResourceType
{
    jdbc
            {
                @Override
                protected Map<String, String> mergeWithDefaults(Map<String, String> props)
                {
                    Map<String, String> result = super.mergeWithDefaults(props);
                    result.putIfAbsent("type", DataSource.class.getName());
                    for (PoolProperty poolProperty : PoolProperty.values())
                        result.putIfAbsent(poolProperty.name(), poolProperty.getDefaultValue());
                    return result;
                }

                @Override
                public void addResource(String name, Map<String, String> props, StandardContext context) throws ConfigException
                {
                    String displayName = props.remove("displayName");
                    if (displayName != null)
                    {
                        context.addParameter(name + ":DisplayName", displayName);
                    }
                    String logQueries = props.remove("logQueries");
                    if (logQueries != null)
                    {
                        context.addParameter(name + ":LogQueries", logQueries);
                    }

                    super.addResource(name, props, context);
                }
            },
    jms
            {
                @Override
                protected Map<String, String> mergeWithDefaults(Map<String, String> props)
                {
                    Map<String, String> result = super.mergeWithDefaults(props);
                    result.putIfAbsent("type", "org.apache.activemq.ActiveMQConnectionFactory");
                    result.putIfAbsent("factory", "org.apache.activemq.jndi.JNDIReferenceFactory");
                    result.putIfAbsent("description", "JMS Connection Factory");
                    result.putIfAbsent("brokerName", "LocalActiveMQBroker");
                    return result;
                }
            },
    generic;

    protected Map<String, String> mergeWithDefaults(Map<String, String> props)
    {
        Map<String, String> result = new CaseInsensitiveKeyMap<>();
        result.putAll(props);
        result.putIfAbsent("auth", "Container");
        return result;
    }

    public void addResource(String name, Map<String, String> props, StandardContext context) throws ConfigException
    {
        props = mergeWithDefaults(props);
        ContextResource contextResource = new ContextResource();
        // Handle resource properties with explicit setters
        contextResource.setName(name);

        if (!props.containsKey("type"))
        {
            throw new ConfigException("Resource configuration error: 'type' is not defined for resource '%s'".formatted(name));
        }

        contextResource.setType(props.remove("type"));
        contextResource.setDescription(props.remove("description"));
        contextResource.setLookupName(props.remove("lookupName"));
        if (props.containsKey("scope"))
        {
            contextResource.setScope(props.remove("scope"));
        }
        contextResource.setAuth(props.remove("auth"));

        // Set remaining properties
        for (Map.Entry<String, String> prop : props.entrySet())
        {
            contextResource.setProperty(prop.getKey(), prop.getValue());
        }
        context.getNamingResources().addResource(contextResource);
    }
}
