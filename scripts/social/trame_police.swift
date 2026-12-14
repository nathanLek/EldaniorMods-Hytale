// Trame une police en petites images (une par caractere) pour la plaque de nom 3D (gen_plaque_nom.py).
// Usage : swift trame_police.swift <police.ttf> <taille> <largeur_cellule> <hauteur_cellule> <ligne_de_base> <epaississement> <caracteres>
// Sortie (stdout) : JSON { "<caractere>": [ligne0, ligne1, ...] } ; chaque ligne = liste de couvertures 0..255.
import CoreText
import CoreGraphics
import Foundation

let a = CommandLine.arguments
let path = a[1]
let size = CGFloat(Double(a[2])!)
let W = Int(a[3])!, H = Int(a[4])!
let baseline = CGFloat(Double(a[5])!)       // pixels sous la ligne de base (jambages)
let stroke = CGFloat(Double(a[6])!)         // trait ajoute autour des lettres (0 = aucun)
let chars = a[7]

let descs = CTFontManagerCreateFontDescriptorsFromURL(URL(fileURLWithPath: path) as CFURL) as! [CTFontDescriptor]
let font = CTFontCreateWithFontDescriptor(descs[0], size, nil)
var out: [String: [[Int]]] = [:]

for ch in chars {
    let s = String(ch)
    var buf = [UInt8](repeating: 0, count: W * H)
    let space = CGColorSpaceCreateDeviceGray()
    let ctx = CGContext(data: &buf, width: W, height: H, bitsPerComponent: 8, bytesPerRow: W, space: space,
                        bitmapInfo: CGImageAlphaInfo.none.rawValue)!
    ctx.setFillColor(CGColor(gray: 0, alpha: 1))
    ctx.fill(CGRect(x: 0, y: 0, width: W, height: H))
    ctx.setShouldAntialias(true)
    ctx.setFillColor(CGColor(gray: 1, alpha: 1))
    ctx.setStrokeColor(CGColor(gray: 1, alpha: 1))
    let attr = NSAttributedString(string: s, attributes: [NSAttributedString.Key(kCTFontAttributeName as String): font,
                                                          NSAttributedString.Key(kCTForegroundColorFromContextAttributeName as String): true])
    let line = CTLineCreateWithAttributedString(attr)
    let width = CGFloat(CTLineGetTypographicBounds(line, nil, nil, nil))
    ctx.textPosition = CGPoint(x: (CGFloat(W) - width) / 2, y: baseline)
    if stroke > 0 {
        ctx.setLineWidth(stroke)
        ctx.setTextDrawingMode(.fillStroke)
    }
    CTLineDraw(line, ctx)
    var rows: [[Int]] = []
    for y in 0..<H {                      // le tampon CoreGraphics commence par la ligne du haut
        var r: [Int] = []
        for x in 0..<W { r.append(Int(buf[y * W + x])) }
        rows.append(r)
    }
    out[s] = rows
}
let data = try! JSONSerialization.data(withJSONObject: out)
FileHandle.standardOutput.write(data)
