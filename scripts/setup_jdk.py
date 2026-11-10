import os
import sys
import urllib.request
import zipfile
import shutil

JDK_DIR = r"C:\Users\Shree\.jdk"
ZIP_PATH = os.path.join(JDK_DIR, "openjdk17.zip")
TARGET_DIR = os.path.join(JDK_DIR, "jdk-17")
URL = "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse"

os.makedirs(JDK_DIR, exist_ok=True)

if not os.path.exists(TARGET_DIR):
    print(f"Downloading OpenJDK 17 from {URL} to {ZIP_PATH}...")
    headers = {'User-Agent': 'Mozilla/5.0'}
    req = urllib.request.Request(URL, headers=headers)
    
    with urllib.request.urlopen(req) as response, open(ZIP_PATH, 'wb') as out_file:
        total_size = int(response.info().get('Content-Length', -1))
        downloaded = 0
        block_size = 1024 * 1024  # 1MB chunks
        
        while True:
            buffer = response.read(block_size)
            if not buffer:
                break
            downloaded += len(buffer)
            out_file.write(buffer)
            if total_size > 0:
                percent = (downloaded / total_size) * 100
                print(f"Downloaded {downloaded / (1024*1024):.1f}MB of {total_size / (1024*1024):.1f}MB ({percent:.1f}%)", end='\r')
            else:
                print(f"Downloaded {downloaded / (1024*1024):.1f}MB", end='\r')
    
    print("\nDownload complete. Extracting...")
    with zipfile.ZipFile(ZIP_PATH, 'r') as zip_ref:
        # Find top level dir inside zip
        top_dirs = {item.split('/')[0] for item in zip_ref.namelist() if '/' in item}
        zip_ref.extractall(JDK_DIR)
        for td in top_dirs:
            extracted_path = os.path.join(JDK_DIR, td)
            if os.path.isdir(extracted_path) and td.startswith("jdk-17"):
                if os.path.exists(TARGET_DIR):
                    shutil.rmtree(TARGET_DIR)
                os.rename(extracted_path, TARGET_DIR)
                break
    
    if os.path.exists(ZIP_PATH):
        os.remove(ZIP_PATH)
    print(f"OpenJDK 17 installed successfully at {TARGET_DIR}")
else:
    print(f"OpenJDK 17 already exists at {TARGET_DIR}")
