<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="copies" required="true" type="java.util.List" %>
<%@ attribute name="cloth" required="true" type="java.lang.Long" %>
<%@ attribute name="label" required="false" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%-- The spine shelf: every physical copy of one book drawn as a spine.
     Usage: <lib:shelf copies="${copies}" cloth="${book.categoryId}" label="Design Patterns"/>
     cloth = category id; "cloth mod 4" picks one of the four bookcloth colours, so a
     category always wears the same colour. Each spine links to the copy's table row
     (id="copy-<id>"). Status is written in text too, never shown by colour alone. --%>
<c:set var="clothClass" value="cloth-${cloth % 4}"/>
<div class="shelf ${clothClass}" role="list" aria-label="Copies of ${fn:escapeXml(label)} on the shelf">
    <c:forEach var="cp" items="${copies}">
        <c:choose>
            <c:when test="${cp.status == 'ON_LOAN'}">
                <a class="spine on-loan" role="listitem" href="#copy-${cp.id}"
                   aria-label="Copy ${fn:escapeXml(cp.barcode)}: on loan, due ${cp.dueDate}">
                    <span class="spine-code"><c:out value="${cp.barcode}"/></span>
                    <span class="spine-note">due ${cp.dueDate.dayOfMonth} ${fn:substring(cp.dueDate.month, 0, 3)}</span>
                </a>
            </c:when>
            <c:when test="${cp.status == 'LOST'}">
                <a class="spine lost" role="listitem" href="#copy-${cp.id}"
                   aria-label="Copy ${fn:escapeXml(cp.barcode)}: lost">
                    <span class="spine-code"><c:out value="${cp.barcode}"/></span>
                    <span class="spine-note">lost</span>
                </a>
            </c:when>
            <c:otherwise>
                <a class="spine" role="listitem" href="#copy-${cp.id}"
                   aria-label="Copy ${fn:escapeXml(cp.barcode)}: available">
                    <span class="spine-code"><c:out value="${cp.barcode}"/></span>
                    <span class="spine-note">in</span>
                </a>
            </c:otherwise>
        </c:choose>
    </c:forEach>
</div>
<div class="shelf-legend ${clothClass}" aria-hidden="true">
    <span class="lg-in">on the shelf</span><span class="lg-out">on loan (gap)</span><span class="lg-lost">lost</span>
</div>
