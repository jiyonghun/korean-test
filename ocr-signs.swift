import Foundation
import Vision
import ImageIO
let paths = CommandLine.arguments.dropFirst()
for path in paths {
 do {
 let request = VNRecognizeTextRequest()
 request.recognitionLevel = .accurate
 request.recognitionLanguages = ["ko-KR", "en-US"]
 request.usesLanguageCorrection = false
 try VNImageRequestHandler(url: URL(fileURLWithPath: path)).perform([request])
 var lines: [[String: Any]] = []
 for observation in request.results ?? [] {
 guard let text = observation.topCandidates(1).first else {continue}
 var chars: [[String: Any]] = []
 for index in text.string.indices {
 let end = text.string.index(after: index)
 if let box = try? text.boundingBox(for: index..<end) {
 let b = box.boundingBox
 chars.append(["text": String(text.string[index]), "box": [b.minX,1-b.maxY,b.width,b.height]])
 }
 }
 lines.append(["text":text.string,"confidence":text.confidence,"chars":chars])
 }
 let data = try JSONSerialization.data(withJSONObject: ["file":path,"lines":lines],options:[.sortedKeys])
 print(String(data:data,encoding:.utf8)!)
 } catch {fputs("OCR error: \(path): \(error)\n",stderr)}
}
