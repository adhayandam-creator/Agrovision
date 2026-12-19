// AGROVISION — Multi-Image & Mobile Camera Uploader Manager
class ImageUploadManager {
  constructor(optionsOrContainer, legacyInputId, legacyCounterId) {
    if (typeof optionsOrContainer === "string") {
      this.container = document.getElementById(optionsOrContainer);
      this.fileInput = document.getElementById(legacyInputId);
      this.cameraInput = document.getElementById("cameraInput");
      this.dropZone = document.getElementById("dropZoneArea");
      this.counterEl = document.getElementById(legacyCounterId);
      this.onFilesChange = null;
    } else {
      const opts = optionsOrContainer || {};
      this.container = document.getElementById(opts.containerId);
      this.fileInput = document.getElementById(opts.inputId || "cropImageInput");
      this.cameraInput = document.getElementById(opts.cameraInputId || "cameraInput");
      this.dropZone = document.getElementById(opts.dropZoneId || "dropZoneArea");
      this.counterEl = document.getElementById(opts.counterId || "fileCounter");
      this.onFilesChange = opts.onFilesChange || null;
    }

    this.files = []; // Array of File objects
    this.maxFiles = 5;
    this.maxFileSize = 15 * 1024 * 1024; // 15 MB

    this._bindEvents();
  }

  _bindEvents() {
    // Gallery file input
    if (this.fileInput) {
      this.fileInput.addEventListener("change", (e) => {
        if (e.target.files && e.target.files.length > 0) {
          this.addFiles(Array.from(e.target.files));
        }
        this.fileInput.value = "";
      });
    }

    // Dedicated Mobile camera input
    if (this.cameraInput) {
      this.cameraInput.addEventListener("change", (e) => {
        if (e.target.files && e.target.files.length > 0) {
          this.addFiles(Array.from(e.target.files));
        }
        this.cameraInput.value = "";
      });
    }

    // Drag-and-drop zone
    if (this.dropZone) {
      ["dragenter", "dragover"].forEach((eventName) => {
        this.dropZone.addEventListener(eventName, (e) => {
          e.preventDefault();
          e.stopPropagation();
          this.dropZone.classList.add("drag-over");
        });
      });

      ["dragleave", "dragend"].forEach((eventName) => {
        this.dropZone.addEventListener(eventName, (e) => {
          e.preventDefault();
          e.stopPropagation();
          this.dropZone.classList.remove("drag-over");
        });
      });

      this.dropZone.addEventListener("drop", (e) => {
        e.preventDefault();
        e.stopPropagation();
        this.dropZone.classList.remove("drag-over");

        if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length > 0) {
          this.addFiles(Array.from(e.dataTransfer.files));
        }
      });
    }
  }

  addFiles(newFiles) {
    let rejectedCount = 0;
    let oversizeCount = 0;

    for (const file of newFiles) {
      // Check MIME type or extension
      const isImg = file.type.startsWith("image/") || /\.(jpe?g|png|webp)$/i.test(file.name);
      if (!isImg) {
        rejectedCount++;
        continue;
      }

      if (file.size > this.maxFileSize) {
        oversizeCount++;
        continue;
      }

      if (this.files.length >= this.maxFiles) {
        break;
      }

      // Check if duplicate filename & size
      const isDuplicate = this.files.some(
        (f) => f.name === file.name && f.size === file.size
      );
      if (!isDuplicate) {
        this.files.push(file);
      }
    }

    if (rejectedCount > 0) {
      this._showToast(`Ignored ${rejectedCount} unsupported file(s). Please upload JPG, PNG, or WebP.`);
    }
    if (oversizeCount > 0) {
      this._showToast(`Ignored ${oversizeCount} file(s) larger than 15 MB limit.`);
    }

    this.render();
    if (typeof this.onFilesChange === "function") {
      this.onFilesChange(this.files);
    }
  }

  removeFile(index) {
    if (index >= 0 && index < this.files.length) {
      this.files.splice(index, 1);
      this.render();
      if (typeof this.onFilesChange === "function") {
        this.onFilesChange(this.files);
      }
    }
  }

  getFiles() {
    return this.files;
  }

  clear() {
    this.files = [];
    this.render();
    if (typeof this.onFilesChange === "function") {
      this.onFilesChange(this.files);
    }
  }

  render() {
    if (!this.container) return;
    this.container.innerHTML = "";

    this.files.forEach((file, idx) => {
      const card = document.createElement("div");
      card.className = "specimen-preview-card";

      const img = document.createElement("img");
      const objUrl = URL.createObjectURL(file);
      img.src = objUrl;
      img.alt = file.name || `Specimen ${idx + 1}`;
      img.className = "cursor-pointer hover:opacity-90";
      img.title = "Click to enlarge";
      img.onclick = (e) => {
        e.stopPropagation();
        this._openLightbox(objUrl, file.name);
      };

      const info = document.createElement("div");
      info.className = "flex-1 min-w-0 pr-6";
      const sizeStr = (file.size / 1024).toFixed(0) + " KB";
      info.innerHTML = `
        <div class="text-xs font-bold text-gray-900 truncate">${file.name}</div>
        <div class="text-[10px] text-gray-500 font-medium">${sizeStr} • Specimen #${idx + 1}</div>
      `;

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "absolute top-2 right-2 w-6 h-6 rounded-full bg-gray-100 hover:bg-rose-100 text-gray-500 hover:text-rose-700 font-bold flex items-center justify-center text-sm transition";
      delBtn.innerHTML = "&times;";
      delBtn.title = "Remove this photo";
      delBtn.onclick = (e) => {
        e.stopPropagation();
        this.removeFile(idx);
      };

      card.appendChild(img);
      card.appendChild(info);
      card.appendChild(delBtn);
      this.container.appendChild(card);
    });

    if (this.counterEl) {
      if (this.files.length === 0) {
        this.counterEl.innerText = `0 / ${this.maxFiles} photos selected (Multi-angle photos improve accuracy)`;
        this.counterEl.className = "text-xs text-gray-500 mt-2";
      } else {
        this.counterEl.innerText = `✓ ${this.files.length} / ${this.maxFiles} photos loaded for multi-slice SAHI analysis`;
        this.counterEl.className = "text-xs text-emerald-800 font-bold mt-2";
      }
    }
  }

  _openLightbox(src, title) {
    const box = document.createElement("div");
    box.className = "image-lightbox";
    box.onclick = () => box.remove();

    box.innerHTML = `
      <div class="relative max-w-2xl max-h-[90vh] bg-stone-900 rounded-2xl p-2.5 overflow-hidden shadow-2xl" onclick="event.stopPropagation()">
        <img src="${src}" class="max-w-full max-h-[80vh] object-contain rounded-xl mx-auto" alt="${title}" />
        <div class="flex items-center justify-between pt-2 px-1 text-white text-xs">
          <span class="font-bold truncate">${title}</span>
          <button type="button" class="bg-stone-800 hover:bg-stone-700 text-white px-3 py-1 rounded-lg text-xs font-bold" onclick="this.closest('.image-lightbox').remove()">Close &times;</button>
        </div>
      </div>
    `;
    document.body.appendChild(box);
  }

  _showToast(msg) {
    if (typeof alert === "function") {
      alert(msg);
    }
  }
}

window.ImageUploadManager = ImageUploadManager;
