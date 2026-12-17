import { useEffect, useState } from "react";
import {
  cancelStay,
  completeStay,
  createStay,
  fetchDailyReport,
  fetchHealth,
  fetchHistory,
  fetchStays,
  rescheduleStay,
} from "./api/staysApi";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [history, setHistory] = useState(null);
  const [reportDate, setReportDate] = useState("2026-12-20");
  const [report, setReport] = useState(null);
  const [banner, setBanner] = useState(null);

  async function refreshList(nextStatus = statusFilter, nextPetName = petNameFilter) {
    try {
      const [healthData, staysData] = await Promise.all([
        fetchHealth(),
        fetchStays({ status: nextStatus, petName: nextPetName }),
      ]);
      setToday(healthData.today);
      setStays(staysData.stays);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createStay({ ...form, nights: Number(form.nights) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.stay.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }

    async function handleCancel(stay) {
      try {
        await cancelStay(stay.id);
        setBanner({ type: "ok", text: `Đã huỷ đơn #${stay.id}` });
        await refreshList();
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handleReschedule(stay) {
      const newDate = window.prompt("Nhập ngày nhận chuồng mới (YYYY-MM-DD):");
      if (!newDate) return;
      try {
        const data = await rescheduleStay(stay.id, newDate);
        setBanner({ type: "ok", text: `Đã đổi đơn #${stay.id}; phí lần đổi ${data.fee.toLocaleString("vi-VN")} VND` });
        await refreshList();
        await showHistory(stay.id);
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function showHistory(stayId) {
      try {
        const data = await fetchHistory(stayId);
        setHistory({ stayId, items: data.history });
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handleComplete(stay) {
      const loyaltyCode = window.prompt("Nhập mã ưu đãi (bỏ trống nếu không có):") || "";
      try {
        const data = await completeStay(stay.id, loyaltyCode.trim());
        setBanner({
          type: "ok",
          text: `Đã hoàn tất #${stay.id}; thực thu ${data.stay.finalAmount.toLocaleString("vi-VN")} VND`,
        });
        await refreshList();
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handleReport(event) {
      event.preventDefault();
      try {
        setReport(await fetchDailyReport(reportDate));
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <div className="filter-row">
          <input
            placeholder="Lọc theo tên thú cưng"
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
          />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="button" onClick={() => refreshList(statusFilter, petNameFilter)}>
            Lọc
          </button>
        </div>

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Thú cưng</th>
              <th>Chủ nuôi</th>
              <th>Chuồng</th>
              <th>Ngày nhận</th>
              <th>Số đêm</th>
              <th>Tổng tiền</th>
              <th>Phí đổi</th>
              <th>Số lần đổi</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {stays.map((stay) => (
              <tr key={stay.id}>
                <td>{stay.id}</td>
                <td>{stay.petName}</td>
                <td>{stay.ownerName}</td>
                <td>{stay.kennelType}</td>
                <td>{stay.checkInDate}</td>
                <td>{stay.nights}</td>
                <td>{stay.totalPrice.toLocaleString("vi-VN")}</td>
                <td>{(stay.totalFee || 0).toLocaleString("vi-VN")}</td>
                <td>{stay.rescheduleCount || 0}</td>
                <td>{stay.status}</td>
                <td>
                  {stay.status === "BOOKED" && (
                    <>
                      <button type="button" className="secondary" onClick={() => handleCancel(stay)}>Huỷ</button>
                      <button type="button" className="secondary" onClick={() => handleReschedule(stay)}>Đổi ngày</button>
                      <button type="button" onClick={() => handleComplete(stay)}>Hoàn tất</button>
                    </>
                  )}
                  <button type="button" className="secondary" onClick={() => showHistory(stay.id)}>Lịch sử</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {history && (
        <div className="card">
          <h3>Lịch sử đổi lịch đơn #{history.stayId}</h3>
          {history.items.length === 0 ? (
            <p>Chưa có lần đổi lịch.</p>
          ) : (
            <table>
              <thead>
                <tr><th>Ngày cũ</th><th>Ngày mới</th><th>Báo trước</th><th>Phí</th><th>Ngày thực hiện</th></tr>
              </thead>
              <tbody>
                {history.items.map((item) => (
                  <tr key={item.id}>
                    <td>{item.oldDate}</td><td>{item.newDate}</td><td>{item.daysBefore}</td>
                    <td>{item.fee.toLocaleString("vi-VN")}</td><td>{item.createdAt}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <button type="button" className="secondary" onClick={() => setHistory(null)}>Đóng</button>
        </div>
      )}

      <div className="card">
        <h3>Báo cáo theo ngày</h3>
        <form className="filter-row" onSubmit={handleReport}>
          <input type="date" value={reportDate} onChange={(e) => setReportDate(e.target.value)} required />
          <button type="submit">Xem báo cáo</button>
        </form>
        {report && (
          <div>
            <p><strong>Ngày:</strong> {report.date}</p>
            <p>
              SMALL: {report.capacity.SMALL.booked}/4 đã đặt, {report.capacity.SMALL.available} chỗ trống
              {" | "}
              LARGE: {report.capacity.LARGE.booked}/4 đã đặt, {report.capacity.LARGE.available} chỗ trống
            </p>
            <p>
              Doanh thu: {report.revenue.count} đơn,
              {" "}tổng tiền {report.revenue.totalPrice.toLocaleString("vi-VN")},
              {" "}phí {report.revenue.totalFee.toLocaleString("vi-VN")},
              {" "}giảm {report.revenue.discount.toLocaleString("vi-VN")},
              {" "}thực thu {report.revenue.finalAmount.toLocaleString("vi-VN")} VND
            </p>
          </div>
        )}
      </div>
    </div>
  );
}
