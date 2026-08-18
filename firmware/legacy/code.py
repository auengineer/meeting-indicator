import time, gc, wifi, socketpool, _asyncio
from feathers2neo import FeatherS2NeoHelper, MatrixMessage, MatrixAnimation
import ssl
import adafruit_requests as requests

# putty and serial port and com #
# baud rate 115200

helper = FeatherS2NeoHelper()
# Turn on the power to the NeoPixel matrix.
helper.set_pixel_matrix_power(True)

# import secrets file for wifi ssid, etc
try:
    from secrets import secrets
except ImportError:
    print("missing config file: secrets.py")
    raise

#connect to wifi network
wifi.radio.connect(secrets["ssid"], secrets["password"])

# Initialise the matrix animation class, passing it the matrix, the animation shape name, and the trail length
# You can use this class to make pretty trail based shape animations
# matrix_anim = MatrixAnimation(helper.matrix, 'spiral', 6)

# Initialise the matrix in Message mode, so you can display scrolling text on it
matrix = MatrixMessage(helper.matrix)

# Use get_characters() to build a message that shows every character in the font
# A great way to visualise al of the chars available
# message = matrix.get_characters()
# for network in wifi.radio.start_scanning_networks():
#    message = message + network.ssid + " "
ip = str(wifi.radio.ipv4_address)
print("ip: " + ip)
mac_buff = wifi.radio.mac_address
mac = ""
if(len(mac_buff) == 6):
    mac = str(hex(mac_buff[0])).lstrip("0x") + ":" + str(hex(mac_buff[1])).lstrip("0x") + ":" + str(hex(mac_buff[2])).lstrip("0x") + ":" + str(hex(mac_buff[3])).lstrip("0x") + ":" + str(hex(mac_buff[4])).lstrip("0x") + ":" + str(hex(mac_buff[5])).lstrip("0x")
print("mac: " + mac)

message = ip

# Set the scroll direction for the message
# valid directions are: direction LEFT, STATIC, RIGHT,
matrix.scroll_direction = matrix.STATIC

# Set the display rotation
matrix.display_rotation = 0

# Setup the message, passing it the message, the scroll delay step in ms (default is 0.2) and if there should be padding between each character, or if they should butt up against eachother (default is True)
matrix.setup_message(message, delay=0, use_padding=False)
while matrix.show_message(color=[255, 0, 0], brightness=0.3, fade_out=0.2):
    time.sleep(0.01)

dirtyLength = 300

# register this device with iMAS API
if len(secrets["imas_api"]) > 1 and len(mac) > 1:
    socket = socketpool.SocketPool(wifi.radio)
    https = requests.Session(socket, ssl.create_default_context())

    register_url = secrets["imas_api"] + "device/register/" + mac + "?EndpointAPI=" + ip + ":" + str(secrets["listen_port"]) + "&DeviceType=PATLITE&"

    response = https.get(register_url)
    response.close()


def clean():
    helper.pixel[0] = (255, 0, 0)

    for i in range(25):
        helper.matrix[i] = (255, 0, 0)

def inuse():
    helper.pixel[0] = (0, 0, 255)

    for i in range(25):
        helper.matrix[i] = (0, 0, 255)

def dirty():
    helper.pixel[0] = (0, 255, 255)

    for i in range(25):
        helper.matrix[i] = (0, 255, 255)

def dirtyFlash():
    matrix_anim = MatrixAnimation(helper.matrix, 'spiral', 7)
    values = range(dirtyLength);
    for i in values:
        helper.pixel[0] = (0, 255, 255)
        matrix_anim.matrix[i] = (0, 255, 255)

def clear():
    helper.pixel[0] = (0, 0, 0)

    for i in range(25):
        helper.matrix[i] = (0, 0, 0)

def error():
    helper.pixel[0] = (0, 255, 0)

    for i in range(25):
        helper.matrix[i] = (0, 255, 0)

def handle_command(command):
    clean_data = [0x41, 0x42, 0x44, 0x00, 0x00, 0x07, 0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x00]
    inuse_data = [0x41, 0x42, 0x44, 0x00, 0x00, 0x07, 0x06, 0x06, 0x06, 0x06, 0x06, 0x00, 0x00]
    dirty_data = [0x41, 0x42, 0x44, 0x00, 0x00, 0x07, 0x07, 0x07, 0x07, 0x07, 0x07, 0x00, 0x00]
    dirtyFlash_data = [0x41, 0x42, 0x44, 0x00, 0x00, 0x07, 0x07, 0x07, 0x07, 0x07, 0x07, 0x01, 0x00]
    clear_data = [0x41, 0x42, 0x43, 0x00, 0x00, 0x00]
    if list(command) == clean_data:
        # Handle clean state command
        clean()
        pass
    elif list(command) == inuse_data:
        inuse()
        # Handle in-use state command
        pass
    elif list(command) == dirty_data:
        # Handle dirty state command
        dirty()
        pass
    elif list(command) == dirtyFlash_data:
        # Handle dirty state command
        dirtyFlash()
        pass
    elif list(command) == clear_data:
        clear()
        # Handle in-use state command
        pass

try:
    # Server Setup
    pool = socketpool.SocketPool(wifi.radio)
    server_socket = pool.socket(pool.AF_INET, pool.SOCK_STREAM)
    server_socket.bind((str(wifi.radio.ipv4_address), secrets["listen_port"]))  # Replace with desired IP address and port
    #server_socket.bind(("192.168.85.150", secrets["listen_port"]))  # Replace with desired IP address and port
    server_socket.listen(1)
    time.sleep(1)
    clean()
    time.sleep(2)
    clear()
    print("Success")

    while True:
        client_socket, client_address = server_socket.accept()
        print("Connected to:", client_address)
        while True:
            try:
                buffer = bytearray(1024)
                num_bytes = client_socket.recv_into(buffer)

                if num_bytes == 0:
                    break

                data = buffer[:num_bytes]  # .decode("utf-8") (for getting plain text)
                print("Received command:", data)
                handle_command(data)
            except OSError as e:
                if e.args[0] == 11:  # Errno 11: EAGAIN
                    # No data available, wait for a short moment
                    time.sleep(0.1)
                else:
                    raise

        client_socket.close()


    helper.pixel[0] = (255, 0, 0)

except Exception as e:
    print(e)
    error()
