import os
import shutil
import tempfile
import subprocess
import ctypes
from datetime import datetime
import customtkinter as ctk
import psutil

ctk.set_appearance_mode("dark")
ctk.set_default_color_theme("blue")


class FriendShieldApp(ctk.CTk):
    def __init__(self):
        super().__init__()
        self.title("FriendShield PC")
        self.geometry("700x560")
        self.resizable(False, False)

        header = ctk.CTkFrame(self, fg_color="transparent")
        header.pack(fill="x", padx=22, pady=(16, 6))

        ctk.CTkLabel(
            header,
            text="FriendShield",
            font=ctk.CTkFont(size=24, weight="bold"),
        ).pack(side="left")

        ctk.CTkLabel(
            header,
            text="PC Edition • По полочкам",
            font=ctk.CTkFont(size=13),
            text_color="#8E9AA8",
        ).pack(side="left", padx=(12, 0), pady=(6, 0))

        self.tabs = ctk.CTkTabview(self, corner_radius=12)
        self.tabs.pack(fill="both", expand=True, padx=22, pady=(4, 18))

        tab_clean = self.tabs.add("Очистка и система")
        tab_games = self.tabs.add("Игры и отчёт")
        tab_log = self.tabs.add("Журнал")

        # Вкладка 1: Очистка и система
        stats_frame = ctk.CTkFrame(tab_clean, corner_radius=10)
        stats_frame.pack(fill="x", padx=8, pady=(8, 14))
        stats_frame.grid_columnconfigure((0, 1, 2), weight=1)

        self.cpu_label = ctk.CTkLabel(stats_frame, text="ЦП: —", font=ctk.CTkFont(size=14, weight="bold"))
        self.cpu_label.grid(row=0, column=0, padx=14, pady=14, sticky="w")

        self.ram_label = ctk.CTkLabel(stats_frame, text="ОЗУ: —", font=ctk.CTkFont(size=14, weight="bold"))
        self.ram_label.grid(row=0, column=1, padx=14, pady=14, sticky="w")

        self.disk_label = ctk.CTkLabel(stats_frame, text="Диск C: —", font=ctk.CTkFont(size=14, weight="bold"))
        self.disk_label.grid(row=0, column=2, padx=14, pady=14, sticky="w")

        ctk.CTkButton(
            tab_clean,
            text="Очистить временные файлы (TEMP)",
            height=44,
            command=self.clean_temp,
        ).pack(fill="x", padx=8, pady=6)

        ctk.CTkButton(
            tab_clean,
            text="Очистить корзину",
            height=44,
            fg_color="#3B4252",
            hover_color="#4C566A",
            command=self.empty_recycle_bin,
        ).pack(fill="x", padx=8, pady=6)

        ctk.CTkButton(
            tab_clean,
            text="Обновить статус системы",
            height=44,
            fg_color="#2E7D32",
            hover_color="#388E3C",
            command=self.update_stats,
        ).pack(fill="x", padx=8, pady=6)

        # Вкладка 2: Игры и отчёт
        ctk.CTkLabel(
            tab_games,
            text="Быстрая подготовка к запуску игр и диагностика",
            font=ctk.CTkFont(size=14, weight="bold"),
            anchor="w",
        ).pack(fill="x", padx=8, pady=(10, 8))

        ctk.CTkButton(
            tab_games,
            text="Открыть Игровой режим Windows",
            height=44,
            fg_color="#5E35B1",
            hover_color="#673AB7",
            command=self.open_game_mode,
        ).pack(fill="x", padx=8, pady=6)

        ctk.CTkButton(
            tab_games,
            text="Открыть Диспетчер задач",
            height=44,
            fg_color="#3B4252",
            hover_color="#4C566A",
            command=self.open_task_manager,
        ).pack(fill="x", padx=8, pady=6)

        ctk.CTkButton(
            tab_games,
            text="Копировать отчёт о системе",
            height=44,
            fg_color="#1976D2",
            hover_color="#1E88E5",
            command=self.copy_report,
        ).pack(fill="x", padx=8, pady=6)

        # Вкладка 3: Журнал
        self.log_box = ctk.CTkTextbox(
            tab_log,
            height=270,
            corner_radius=10,
            font=ctk.CTkFont(family="Consolas", size=12),
        )
        self.log_box.pack(fill="both", expand=True, padx=8, pady=(8, 10))
        self.log_box.configure(state="disabled")

        ctk.CTkButton(
            tab_log,
            text="Очистить журнал",
            height=38,
            fg_color="#3B4252",
            hover_color="#4C566A",
            command=self.clear_log,
        ).pack(fill="x", padx=8, pady=(0, 6))

        self.log("FriendShield PC запущен.")
        self.update_stats()

    def log(self, message: str):
        ts = datetime.now().strftime("%H:%M:%S")
        self.log_box.configure(state="normal")
        self.log_box.insert("end", f"[{ts}] {message}\n")
        self.log_box.see("end")
        self.log_box.configure(state="disabled")

    def clear_log(self):
        self.log_box.configure(state="normal")
        self.log_box.delete("1.0", "end")
        self.log_box.configure(state="disabled")

    def update_stats(self):
        cpu = psutil.cpu_percent(interval=0.2)
        ram = psutil.virtual_memory()
        ram_used_gb = ram.used / (1024 ** 3)
        ram_total_gb = ram.total / (1024 ** 3)

        try:
            disk = psutil.disk_usage("C:\\")
            disk_free_gb = disk.free / (1024 ** 3)
            self.disk_label.configure(text=f"Диск C: свободно {disk_free_gb:.1f} ГБ")
        except Exception:
            self.disk_label.configure(text="Диск C: недоступен")

        self.cpu_label.configure(text=f"ЦП: {cpu:.1f}%")
        self.ram_label.configure(text=f"ОЗУ: {ram_used_gb:.1f} / {ram_total_gb:.1f} ГБ ({ram.percent:.0f}%)")
        self.log(f"Статус обновлён — ЦП: {cpu:.1f}%, ОЗУ: {ram.percent:.0f}%")

    def clean_temp(self):
        temp_dir = tempfile.gettempdir()
        removed_files = 0
        freed_bytes = 0

        for entry in os.listdir(temp_dir):
            full_path = os.path.join(temp_dir, entry)
            try:
                if os.path.isfile(full_path) or os.path.islink(full_path):
                    size = os.path.getsize(full_path)
                    os.unlink(full_path)
                    removed_files += 1
                    freed_bytes += size
                elif os.path.isdir(full_path):
                    dir_size = sum(
                        os.path.getsize(os.path.join(r, f))
                        for r, _, files in os.walk(full_path)
                        for f in files
                    )
                    shutil.rmtree(full_path, ignore_errors=True)
                    removed_files += 1
                    freed_bytes += dir_size
            except Exception:
                continue

        freed_mb = freed_bytes / (1024 ** 2)
        self.log(f"TEMP очищен: удалено объектов — {removed_files}, освобождено ~{freed_mb:.1f} МБ.")
        self.update_stats()

    def empty_recycle_bin(self):
        try:
            ctypes.windll.shell32.SHEmptyRecycleBinW(None, None, 0x0007)
            self.log("Корзина очищена.")
        except Exception as e:
            self.log(f"Не удалось очистить корзину: {e}")

    def open_game_mode(self):
        try:
            os.startfile("ms-settings:gaming-gamemode")
            self.log("Открыты настройки Игрового режима Windows.")
        except Exception as e:
            self.log(f"Ошибка открытия настроек: {e}")

    def open_task_manager(self):
        try:
            subprocess.Popen(["taskmgr"])
            self.log("Открыт Диспетчер задач.")
        except Exception as e:
            self.log(f"Ошибка запуска Диспетчера задач: {e}")

    def copy_report(self):
        ram = psutil.virtual_memory()
        cpu = psutil.cpu_percent(interval=0.1)
        report = (
            f"FriendShield PC Report\n"
            f"ЦП: {cpu:.1f}%\n"
            f"ОЗУ: {ram.used / (1024**3):.1f} / {ram.total / (1024**3):.1f} ГБ ({ram.percent:.0f}%)\n"
        )
        self.clipboard_clear()
        self.clipboard_append(report)
        self.log("Отчёт скопирован в буфер обмена.")


if __name__ == "__main__":
    app = FriendShieldApp()
    app.mainloop()
