#!/usr/bin/env python3
"""Check WSDL Fault declarations and optionally test the live SOAP endpoint (no writes)."""
import argparse
import io
from pathlib import Path
from xml.etree import ElementTree as ET
from urllib.request import urlopen, Request
from urllib.error import HTTPError

W = "http://schemas.xmlsoap.org/wsdl/"
S = "http://schemas.xmlsoap.org/wsdl/soap/"
X = "http://www.w3.org/2001/XMLSchema"
ENV = "http://schemas.xmlsoap.org/soap/envelope/"
NS = "http://glowmodest.com/partner-store"
N = {"w": W, "s": S, "x": X}
OPS = ("CheckAvailability", "GetProductStock")
CODES = {"PRODUCT_NOT_FOUND", "INVALID_STOCK_REQUEST"}
ROOT = Path(__file__).resolve().parent.parent


def require(condition, message):
    if not condition:
        raise ValueError(message)


def parse(data):
    # Track in-scope namespaces for QName-valued attributes.
    scopes, stack, pending = {}, [], {}
    parser = ET.iterparse(io.BytesIO(data), events=("start-ns", "start", "end"))
    for event, value in parser:
        if event == "start-ns":
            prefix, uri = value
            pending[prefix or ""] = uri
        elif event == "start":
            scope = dict(stack[-1]) if stack else {}
            scope.update(pending)
            pending.clear()
            stack.append(scope)
            scopes[value] = scope
        else:
            stack.pop()
    return parser.root, scopes


def qname(node, attr, scopes):
    value = node.get(attr, "")
    prefix, sep, local = value.partition(":")
    if not sep:
        local, prefix = prefix, ""
    return (scopes[node].get(prefix), local)


def one(nodes, message):
    require(len(nodes) == 1, message)
    return nodes[0]


def check_schema(schema, scopes):
    require(schema.get("targetNamespace") == NS, "Namespace XSD incorrect")
    kind = one(schema.findall("x:simpleType[@name='StockFaultCode']", N), "StockFaultCode absent")
    codes = {e.get("value") for e in kind.findall("x:restriction/x:enumeration", N)}
    require(codes == CODES, "Codes Fault incorrects")
    for op in OPS:
        name = op + "Fault"
        element = one(schema.findall(f"x:element[@name='{name}']", N), f"XSD: {name} absent")
        require(qname(element, "type", scopes) == (NS, "StockFaultCode"), f"Type de {name} incorrect")


def check_wsdl(data):
    root, scopes = parse(data)
    require(root.tag == f"{{{W}}}definitions" and root.get("targetNamespace") == NS, "WSDL incorrect")
    schema = one(root.findall("w:types/x:schema", N), "XSD inline absent ou ambigu")
    check_schema(schema, scopes)
    for op in OPS:
        name = op + "Fault"
        msg = one(root.findall(f"w:message[@name='{name}']", N), f"Message {name} absent")
        part = one(msg.findall("w:part", N), f"Part {name} absente")
        require(qname(part, "element", scopes) == (NS, name), f"Message {name} mal référencé")
        port = one(root.findall(f"w:portType/w:operation[@name='{op}']/w:fault[@name='{name}']", N), f"wsdl:fault portType {name} absent")
        require(qname(port, "message", scopes) == (NS, name), f"Référence message {name} incorrecte")
        bind = one(root.findall(f"w:binding/w:operation[@name='{op}']/w:fault[@name='{name}']/s:fault", N), f"soap:fault binding {name} absent")
        require(bind.get("name") == name and bind.get("use") == "literal", f"Binding Fault {name} incorrect")
        print(f"OK WSDL: {op} -> {name} (message, portType, binding)")


def check_response(endpoint, op, content, code):
    body = f'<soap:Envelope xmlns:soap="{ENV}"><soap:Body><{op}Request xmlns="{NS}">{content}</{op}Request></soap:Body></soap:Envelope>'
    req = Request(endpoint, data=body.encode(), headers={"Content-Type": "text/xml; charset=utf-8", "SOAPAction": '""'})
    try:
        with urlopen(req, timeout=30) as response:
            status, data = response.status, response.read()
    except HTTPError as error:
        status, data = error.code, error.read()
    require(status == 500, f"{op}: HTTP {status} au lieu de 500")
    root, scopes = parse(data)
    fault = root.find(f"{{{ENV}}}Body/{{{ENV}}}Fault")
    require(fault is not None, f"{op}: SOAP Fault absent")
    fc = fault.find("faultcode")
    require(fc is not None and fc.text, "faultcode absent")
    prefix, sep, local = fc.text.strip().partition(":")
    require(sep and scopes[fc].get(prefix) == ENV and local == "Client", "SOAP Client Fault attendu")
    detail = fault.find(f"detail/{{{NS}}}{op}Fault")
    require(detail is not None and (detail.text or "").strip() == code, f"{op}: détail contractuel incorrect")
    print(f"OK SOAP: {op} / HTTP 500 / Client / {code}")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--wsdl", type=Path, default=ROOT / "contracts/soap/partner-store.wsdl")
    p.add_argument("--live", action="store_true", help="Check live WSDL and two read-only error requests")
    p.add_argument("--base-url", default="http://localhost:8086")
    args = p.parse_args()
    schema, scopes = parse((ROOT / "contracts/soap/partner-store.xsd").read_bytes())
    check_schema(schema, scopes)
    check_wsdl(args.wsdl.read_bytes())
    if args.live:
        endpoint = args.base_url.rstrip("/") + "/ws"
        with urlopen(endpoint + "/partnerStore.wsdl", timeout=30) as response:
            check_wsdl(response.read())
        check_response(endpoint, "GetProductStock", "<productId>missing-soa-test</productId>", "PRODUCT_NOT_FOUND")
        check_response(endpoint, "CheckAvailability", "<productId>1</productId><requestedQuantity>0</requestedQuantity>", "INVALID_STOCK_REQUEST")
    print("Validation SOAP réussie" + (" (live)" if args.live else " (statique)"))


if __name__ == "__main__":
    main()
