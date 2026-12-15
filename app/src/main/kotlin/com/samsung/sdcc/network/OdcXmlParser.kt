package com.samsung.sdcc.network

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

object OdcXmlParser {

    data class OdcResponse(
        val requestId: String,
        val responseName: String,
        val returnCode: String,
        val errorCode: String,
        val errorString: String,
        val singleValues: Map<String, String>,
        val lists: List<Map<String, String>>
    ) {
        val isSuccess: Boolean
            get() = (errorCode == "0" || errorCode.isEmpty()) && (returnCode == "0" || returnCode.isEmpty())
    }

    fun parse(xmlString: String): OdcResponse {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(ByteArrayInputStream(xmlString.toByteArray(Charsets.UTF_8)))
        doc.documentElement.normalize()

        val root = doc.documentElement
        val responseElements = root.getElementsByTagName("response")
        if (responseElements.length == 0) {
            throw IllegalArgumentException("Missing <response> element in XML: $xmlString")
        }

        val respElement = responseElements.item(0) as Element
        val reqId = respElement.getAttribute("id") ?: ""
        val respName = respElement.getAttribute("name") ?: ""
        val returnCode = respElement.getAttribute("returnCode") ?: ""

        var errorCode = ""
        var errorString = ""

        val errorInfoList = respElement.getElementsByTagName("errorInfo")
        if (errorInfoList.length > 0) {
            val errorInfo = errorInfoList.item(0) as Element
            val errorStringList = errorInfo.getElementsByTagName("errorString")
            if (errorStringList.length > 0) {
                val errElem = errorStringList.item(0) as Element
                errorCode = errElem.getAttribute("errorCode") ?: ""
                errorString = errElem.textContent ?: ""
            }
        }

        val singleValues = mutableMapOf<String, String>()
        val lists = mutableListOf<Map<String, String>>()

        val children = respElement.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child.nodeType == Node.ELEMENT_NODE && child.nodeName == "list") {
                val listMap = mutableMapOf<String, String>()
                val listChildren = child.childNodes
                for (j in 0 until listChildren.length) {
                    val valueNode = listChildren.item(j)
                    if (valueNode.nodeType == Node.ELEMENT_NODE && valueNode.nodeName == "value") {
                        val nameAttr = (valueNode as Element).getAttribute("name")
                        val text = valueNode.textContent ?: ""
                        if (nameAttr.isNotEmpty()) {
                            listMap[nameAttr] = text.trim()
                        }
                    }
                }
                lists.add(listMap)
            }
        }

        // If there is exactly one list, populate singleValues with it
        if (lists.isNotEmpty()) {
            singleValues.putAll(lists.first())
        }

        return OdcResponse(
            requestId = reqId,
            responseName = respName,
            returnCode = returnCode,
            errorCode = errorCode,
            errorString = errorString,
            singleValues = singleValues,
            lists = lists
        )
    }
}
