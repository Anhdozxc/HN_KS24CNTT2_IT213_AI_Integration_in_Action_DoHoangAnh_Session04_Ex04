# So sánh Spring MVC và Spring WebFlux trong LLM Streaming

## 1. Đặc điểm của LLM Streaming

Khi ứng dụng sử dụng LLM theo chế độ streaming, phản hồi không được trả về toàn bộ trong một lần mà được gửi dần thành nhiều phần nhỏ.

Đặc điểm chính:

* Thời gian chờ phản hồi có thể kéo dài nhiều giây.
* HTTP connection phải được duy trì trong thời gian sinh nội dung.
* Dữ liệu được gửi liên tục dưới dạng các chunk/token.
* Client có thể ngắt kết nối trước khi LLM hoàn thành phản hồi.

Vì vậy, cách quản lý I/O và connection có ảnh hưởng lớn đến khả năng chịu tải của hệ thống.

---

## 2. Spring Web MVC

Spring Web MVC thường chạy trên mô hình Servlet với thread được sử dụng để xử lý request.

Trong trường hợp request phải chờ LLM trong thời gian dài, thread xử lý request có thể phải tồn tại trong phần lớn thời gian đó.

### Vấn đề có thể xảy ra

**Thread Pool bị chiếm dụng**

Khi số lượng request streaming tăng cao, nhiều thread sẽ đồng thời chờ I/O từ LLM. Nếu số request vượt quá khả năng xử lý của thread pool, các request mới phải chờ tài nguyên.

**Tăng mức sử dụng bộ nhớ**

Mỗi thread cần stack và các tài nguyên runtime riêng. Vì vậy, việc tạo hoặc duy trì quá nhiều thread sẽ làm tăng memory footprint.

**Context Switching**

Khi số thread lớn, hệ điều hành phải chuyển đổi giữa nhiều thread. Chi phí này có thể làm giảm hiệu quả xử lý khi tải tăng.

**Xử lý disconnect phức tạp hơn**

Khi client đóng kết nối, việc quản lý vòng đời của lời gọi upstream cần được xử lý cẩn thận để tránh tiếp tục tiêu tốn tài nguyên hoặc token LLM.

---

## 3. Spring WebFlux

Spring WebFlux được thiết kế cho các ứng dụng có nhiều hoạt động I/O không đồng bộ.

Với Reactor Netty, một số lượng nhỏ event-loop thread có thể quản lý nhiều connection thay vì giữ một thread riêng cho từng request trong thời gian chờ I/O.

### Ưu điểm đối với LLM Streaming

**Non-blocking I/O**

Thread không cần đứng chờ trong toàn bộ khoảng thời gian LLM đang sinh dữ liệu.

**Khả năng mở rộng tốt**

Một số lượng nhỏ event-loop thread có thể quản lý rất nhiều connection đang ở trạng thái chờ I/O.

**Giảm áp lực lên thread pool**

Hệ thống không phải tạo số lượng thread tăng tuyến tính theo số connection streaming.

**Hỗ trợ Reactive Streams**

WebFlux sử dụng Reactor và Reactive Streams, cho phép xây dựng pipeline xử lý dữ liệu streaming và kiểm soát tốc độ phát dữ liệu.

**Cancellation**

Khi client kết thúc kết nối, reactive pipeline có thể được hủy. Điều này giúp giải phóng tài nguyên và hạn chế việc tiếp tục gọi upstream không cần thiết.

---

## 4. So sánh

| Tiêu chí                  | Spring Web MVC                       | Spring WebFlux                                 |
| ------------------------- | ------------------------------------ | ---------------------------------------------- |
| Mô hình xử lý             | Servlet/Blocking                     | Reactive/Non-blocking                          |
| Xử lý I/O dài             | Chiếm thread trong thời gian chờ     | Không cần giữ thread chờ I/O                   |
| Khả năng nhiều connection | Phụ thuộc thread pool                | Phù hợp với số lượng connection lớn            |
| Sử dụng tài nguyên        | Có thể tăng mạnh khi concurrency cao | Hiệu quả hơn với workload I/O                  |
| Streaming                 | Có thể triển khai                    | Phù hợp tự nhiên với reactive streaming        |
| Cancellation              | Cần quản lý rõ ràng                  | Có cơ chế cancellation trong reactive pipeline |
| Backpressure              | Không phải cơ chế cốt lõi            | Được hỗ trợ bởi Reactive Streams               |

---

## 5. Khi nào nên sử dụng?

### Web MVC

Có thể lựa chọn Web MVC khi:

* Hệ thống có lượng request đồng thời vừa phải.
* Phần lớn xử lý là CPU-bound hoặc blocking.
* Ứng dụng hiện tại đã xây dựng trên Servlet stack.
* Không có yêu cầu streaming với concurrency lớn.

### WebFlux

Nên cân nhắc WebFlux khi:

* Có nhiều kết nối giữ lâu.
* Ứng dụng sử dụng SSE hoặc LLM streaming.
* Workload chủ yếu là I/O-bound.
* Cần quản lý cancellation và backpressure.
* Muốn tăng khả năng phục vụ nhiều connection đồng thời mà không tăng thread theo cùng tỷ lệ.

---

## 6. Kiến trúc đề xuất cho LLM Streaming

Một luồng xử lý phù hợp có thể được tổ chức như sau:

```text
Client
   |
   | HTTP / SSE
   v
Spring WebFlux
   |
   | Reactive Pipeline
   v
Spring AI
   |
   v
LLM Provider
   |
   | Streaming chunks
   v
Spring WebFlux
   |
   v
Client
```

Khi client ngắt kết nối, reactive pipeline có thể được cancellation để giải phóng tài nguyên và hạn chế tiếp tục xử lý upstream.

---

## 7. Kết luận

LLM Streaming là workload có đặc điểm **I/O-bound và connection kéo dài**. Với mô hình này, việc giữ thread trong thời gian chờ dữ liệu có thể trở thành điểm nghẽn khi số lượng client tăng.

Spring WebFlux với mô hình reactive và non-blocking I/O phù hợp hơn cho các API streaming có concurrency cao. Tuy nhiên, WebFlux không phải lúc nào cũng tốt hơn Web MVC; lựa chọn cần dựa trên đặc điểm workload và toàn bộ kiến trúc hệ thống.

Đối với API LLM Streaming/SSE có nhiều kết nối đồng thời, WebFlux là lựa chọn đáng ưu tiên vì khả năng quản lý I/O bất đồng bộ, cancellation và backpressure tốt hơn.
