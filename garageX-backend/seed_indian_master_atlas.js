require("dotenv").config();
const mongoose = require("mongoose");
const bcrypt = require("bcryptjs");

const User = require("./src/models/User");
const Brand = require("./src/models/Brand");
const VehicleModel = require("./src/models/VehicleModel");
const ServiceCategory = require("./src/models/ServiceCategory");
const Service = require("./src/models/Service");
const Banner = require("./src/models/Banner");
const Vehicle = require("./src/models/Vehicle");
const Appointment = require("./src/models/Appointment");
const Bill = require("./src/models/Bill");
const WalletTransaction = require("./src/models/WalletTransaction");
const Garage = require("./src/models/Garage");
const SOSRequest = require("./src/models/SOSRequest");
const PartnerRequest = require("./src/models/PartnerRequest");

async function upsertUser({ name, email, phone, passwordHash, role, address = "", walletBalance = 1500, isClubMember = false }) {
  let user = await User.findOne({ email });
  if (!user) {
    user = await User.create({
      name,
      email,
      phone,
      password: passwordHash,
      role,
      address,
      walletBalance,
      isClubMember
    });
  } else {
    user.name = name;
    user.phone = phone;
    user.password = passwordHash;
    user.role = role;
    user.address = address;
    user.walletBalance = walletBalance;
    user.isClubMember = isClubMember;
    await user.save();
  }
  return user;
}

async function seedIndianMasterData() {
  try {
    const mongoUri = process.env.MONGODB_URI || "mongodb+srv://root:Vishal100@garejx.y5piiqn.mongodb.net/?retryWrites=true&w=majority";
    console.log("Connecting to MongoDB Atlas...");
    await mongoose.connect(mongoUri);
    console.log(`Connected to MongoDB Atlas: ${mongoose.connection.name}`);

    // ==========================================
    // 1. SEED USERS (Customers, Mechanics, Admin)
    // ==========================================
    console.log("Seeding Users...");
    const hashedPassword = await bcrypt.hash("password@100", 10);

    const customer = await upsertUser({
      name: "John Customer",
      email: "customer@garejx.com",
      phone: "+91 9876543210",
      passwordHash: hashedPassword,
      role: "USER",
      address: "Satellite Road, Ahmedabad, Gujarat",
      walletBalance: 1500,
      isClubMember: true
    });

    const customer2 = await upsertUser({
      name: "Priya Patel",
      email: "priya.patel@garejx.com",
      phone: "+91 9825011223",
      passwordHash: hashedPassword,
      role: "USER",
      address: "Vesu, Surat, Gujarat",
      walletBalance: 2200,
      isClubMember: true
    });

    const customer3 = await upsertUser({
      name: "Arjun Verma",
      email: "arjun.verma@garejx.com",
      phone: "+91 9898044556",
      passwordHash: hashedPassword,
      role: "USER",
      address: "Alkapuri, Vadodara, Gujarat",
      walletBalance: 850,
      isClubMember: false
    });

    const mechanic = await upsertUser({
      name: "Ramesh Sharma (Senior Technician)",
      email: "mechanic@garejx.com",
      phone: "+91 9876543211",
      passwordHash: hashedPassword,
      role: "MECHANIC",
      address: "Bay 1 & 2, GarejX Prime Workshop"
    });

    const mechanic2 = await upsertUser({
      name: "Suresh Prajapati (AC & Electrical)",
      email: "suresh.mechanic@garejx.com",
      phone: "+91 9825122334",
      passwordHash: hashedPassword,
      role: "MECHANIC",
      address: "Bay 3, GarejX Prime Workshop"
    });

    const mechanic3 = await upsertUser({
      name: "Amit Solanki (Wheel & Brake Specialist)",
      email: "amit.mechanic@garejx.com",
      phone: "+91 9879033445",
      passwordHash: hashedPassword,
      role: "MECHANIC",
      address: "Bay 4, GarejX Prime Workshop"
    });

    const admin = await upsertUser({
      name: "Vikram Malhotra (Workshop Owner)",
      email: "admin@garejx.com",
      phone: "+91 9876543212",
      passwordHash: hashedPassword,
      role: "ADMIN",
      address: "S.G. Highway, Ahmedabad, Gujarat"
    });

    console.log("Seeded 7 Users (3 Customers, 3 Mechanics, 1 Admin).");

    // ==========================================
    // 2. SEED 12 POPULAR INDIAN CAR BRANDS
    // ==========================================
    console.log("Seeding 12 Indian Car Brands...");
    await Brand.deleteMany({});
    await VehicleModel.deleteMany({});

    const brandsData = [
      { name: "Maruti Suzuki", code: "MARUTI", logoUrl: "https://www.carlogos.org/car-logos/suzuki-logo-2001.png", country: "India", order: 1 },
      { name: "Hyundai", code: "HYUNDAI", logoUrl: "https://www.carlogos.org/car-logos/hyundai-logo-2011.png", country: "South Korea", order: 2 },
      { name: "Tata Motors", code: "TATA", logoUrl: "https://www.carlogos.org/car-logos/tata-logo-2000.png", country: "India", order: 3 },
      { name: "Mahindra", code: "MAHINDRA", logoUrl: "https://www.carlogos.org/car-logos/mahindra-logo-2021.png", country: "India", order: 4 },
      { name: "Toyota", code: "TOYOTA", logoUrl: "https://www.carlogos.org/car-logos/toyota-logo-2020.png", country: "Japan", order: 5 },
      { name: "Honda", code: "HONDA", logoUrl: "https://www.carlogos.org/car-logos/honda-logo-2000.png", country: "Japan", order: 6 },
      { name: "Kia", code: "KIA", logoUrl: "https://www.carlogos.org/car-logos/kia-logo-2021.png", country: "South Korea", order: 7 },
      { name: "Volkswagen", code: "VOLKSWAGEN", logoUrl: "https://www.carlogos.org/car-logos/volkswagen-logo-2019.png", country: "Germany", order: 8 },
      { name: "Skoda", code: "SKODA", logoUrl: "https://www.carlogos.org/car-logos/skoda-logo-2023.png", country: "Czech Republic", order: 9 },
      { name: "MG (Morris Garages)", code: "MG", logoUrl: "https://www.carlogos.org/car-logos/mg-logo-2021.png", country: "UK", order: 10 },
      { name: "Renault", code: "RENAULT", logoUrl: "https://www.carlogos.org/car-logos/renault-logo-2021.png", country: "France", order: 11 },
      { name: "Ford", code: "FORD", logoUrl: "https://www.carlogos.org/car-logos/ford-logo-2017.png", country: "USA", order: 12 }
    ];

    const insertedBrands = await Brand.insertMany(brandsData);
    const brandMap = {};
    insertedBrands.forEach((b) => { brandMap[b.code] = b; });
    console.log(`Seeded ${insertedBrands.length} Indian Brands.`);

    // ==========================================
    // 3. SEED 34 CAR MODELS
    // ==========================================
    console.log("Seeding 34 Car Models across 12 Brands...");
    const modelsData = [
      // Maruti Suzuki
      { brand: brandMap["MARUTI"]._id, brandName: "Maruti Suzuki", name: "Swift", bodyType: "Hatchback", imageUrl: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?w=600", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["MARUTI"]._id, brandName: "Maruti Suzuki", name: "Baleno", bodyType: "Hatchback", imageUrl: "https://images.unsplash.com/photo-1583121274602-3e2820c69888?w=600", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },
      { brand: brandMap["MARUTI"]._id, brandName: "Maruti Suzuki", name: "Brezza", bodyType: "Compact SUV", imageUrl: "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=600", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 3 },
      { brand: brandMap["MARUTI"]._id, brandName: "Maruti Suzuki", name: "Dzire", bodyType: "Sedan", imageUrl: "https://images.unsplash.com/photo-1542282088-72c9c27ed0cd?w=600", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 4 },
      { brand: brandMap["MARUTI"]._id, brandName: "Maruti Suzuki", name: "Grand Vitara", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600", supportedFuelTypes: ["PETROL", "HYBRID"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 5 },

      // Hyundai
      { brand: brandMap["HYUNDAI"]._id, brandName: "Hyundai", name: "Creta", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["HYUNDAI"]._id, brandName: "Hyundai", name: "i20", bodyType: "Hatchback", imageUrl: "https://images.unsplash.com/photo-1502877338535-766e1452684a?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },
      { brand: brandMap["HYUNDAI"]._id, brandName: "Hyundai", name: "Venue", bodyType: "Compact SUV", imageUrl: "https://images.unsplash.com/photo-1541899481282-d53bffe3c35d?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 3 },
      { brand: brandMap["HYUNDAI"]._id, brandName: "Hyundai", name: "Verna", bodyType: "Sedan", imageUrl: "https://images.unsplash.com/photo-1555353540-64580b51c258?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 4 },

      // Tata Motors
      { brand: brandMap["TATA"]._id, brandName: "Tata Motors", name: "Nexon", bodyType: "Compact SUV", imageUrl: "https://images.unsplash.com/photo-1511919884226-fd3cad34687c?w=600", supportedFuelTypes: ["PETROL", "DIESEL", "ELECTRIC"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["TATA"]._id, brandName: "Tata Motors", name: "Punch", bodyType: "Micro SUV", imageUrl: "https://images.unsplash.com/photo-1508974239320-0a029497e820?w=600", supportedFuelTypes: ["PETROL", "CNG", "ELECTRIC"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },
      { brand: brandMap["TATA"]._id, brandName: "Tata Motors", name: "Harrier", bodyType: "Full SUV", imageUrl: "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 3 },
      { brand: brandMap["TATA"]._id, brandName: "Tata Motors", name: "Safari", bodyType: "7-Seater SUV", imageUrl: "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=600", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 4 },

      // Mahindra
      { brand: brandMap["MAHINDRA"]._id, brandName: "Mahindra", name: "Thar", bodyType: "4x4 Off-roader", imageUrl: "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["MAHINDRA"]._id, brandName: "Mahindra", name: "Scorpio-N", bodyType: "Full SUV", imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },
      { brand: brandMap["MAHINDRA"]._id, brandName: "Mahindra", name: "XUV700", bodyType: "Luxury SUV", imageUrl: "https://images.unsplash.com/photo-1555353540-64580b51c258?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 3 },

      // Toyota
      { brand: brandMap["TOYOTA"]._id, brandName: "Toyota", name: "Fortuner", bodyType: "Full SUV", imageUrl: "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["TOYOTA"]._id, brandName: "Toyota", name: "Innova Crysta", bodyType: "MPV", imageUrl: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?w=600", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },
      { brand: brandMap["TOYOTA"]._id, brandName: "Toyota", name: "Urban Cruiser Hyryder", bodyType: "Hybrid SUV", imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600", supportedFuelTypes: ["PETROL", "HYBRID", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 3 },

      // Honda
      { brand: brandMap["HONDA"]._id, brandName: "Honda", name: "City", bodyType: "Sedan", imageUrl: "https://images.unsplash.com/photo-1555353540-64580b51c258?w=600", supportedFuelTypes: ["PETROL", "HYBRID"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["HONDA"]._id, brandName: "Honda", name: "Amaze", bodyType: "Compact Sedan", imageUrl: "https://images.unsplash.com/photo-1542282088-72c9c27ed0cd?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },
      { brand: brandMap["HONDA"]._id, brandName: "Honda", name: "Elevate", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 3 },

      // Kia
      { brand: brandMap["KIA"]._id, brandName: "Kia", name: "Seltos", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["KIA"]._id, brandName: "Kia", name: "Sonet", bodyType: "Compact SUV", imageUrl: "https://images.unsplash.com/photo-1541899481282-d53bffe3c35d?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },

      // Volkswagen
      { brand: brandMap["VOLKSWAGEN"]._id, brandName: "Volkswagen", name: "Virtus", bodyType: "Sedan", imageUrl: "https://images.unsplash.com/photo-1555353540-64580b51c258?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["VOLKSWAGEN"]._id, brandName: "Volkswagen", name: "Taigun", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },

      // Skoda
      { brand: brandMap["SKODA"]._id, brandName: "Skoda", name: "Slavia", bodyType: "Sedan", imageUrl: "https://images.unsplash.com/photo-1555353540-64580b51c258?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["SKODA"]._id, brandName: "Skoda", name: "Kushaq", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },

      // MG
      { brand: brandMap["MG"]._id, brandName: "MG (Morris Garages)", name: "Hector", bodyType: "Mid SUV", imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["MG"]._id, brandName: "MG (Morris Garages)", name: "ZS EV", bodyType: "Electric SUV", imageUrl: "https://images.unsplash.com/photo-1511919884226-fd3cad34687c?w=600", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"], order: 2 },

      // Renault
      { brand: brandMap["RENAULT"]._id, brandName: "Renault", name: "Kwid", bodyType: "Hatchback", imageUrl: "https://images.unsplash.com/photo-1502877338535-766e1452684a?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["RENAULT"]._id, brandName: "Renault", name: "Kiger", bodyType: "Compact SUV", imageUrl: "https://images.unsplash.com/photo-1541899481282-d53bffe3c35d?w=600", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 2 },

      // Ford
      { brand: brandMap["FORD"]._id, brandName: "Ford", name: "EcoSport", bodyType: "Compact SUV", imageUrl: "https://images.unsplash.com/photo-1541899481282-d53bffe3c35d?w=600", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"], order: 1 },
      { brand: brandMap["FORD"]._id, brandName: "Ford", name: "Endeavour", bodyType: "Full 4x4 SUV", imageUrl: "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["AUTOMATIC"], order: 2 }
    ];

    const insertedModels = await VehicleModel.insertMany(modelsData);
    console.log(`Seeded ${insertedModels.length} Car Models across 12 Brands.`);

    // ==========================================
    // 4. SEED 12 SERVICE CATEGORIES
    // ==========================================
    console.log("Seeding 12 Service Categories...");
    await ServiceCategory.deleteMany({});
    const categoriesData = [
      { code: "CAR_SERVICES", title: "Car Services", badgeText: "Special Discount", iconName: "car_repair", order: 1 },
      { code: "DENTING_PAINTING", title: "Denting & Painting", badgeText: "Grade-A Booth", iconName: "format_paint", order: 2 },
      { code: "AC_SERVICE", title: "AC Service & Repair", badgeText: "Gas Refill ₹999", iconName: "ac_unit", order: 3 },
      { code: "CAR_SPA", title: "Car Spa & Cleaning", badgeText: "Interior Foam", iconName: "local_car_wash", order: 4 },
      { code: "DETAILING", title: "Detailing Services", badgeText: "9H Ceramic", iconName: "auto_awesome", order: 5 },
      { code: "BATTERIES", title: "Batteries", badgeText: "Free In-Bay Check", iconName: "battery_charging_full", order: 6 },
      { code: "TYRES_WHEELS", title: "Tyres & Wheel Care", badgeText: "Laser Alignment", iconName: "tire_repair", order: 7 },
      { code: "INSPECTIONS", title: "Car Inspections", badgeText: "50-Point Audit", iconName: "fact_check", order: 8 },
      { code: "WINDSHIELDS", title: "Windshields & Lights", badgeText: "OEM Glass", iconName: "lightbulb", order: 9 },
      { code: "SUSPENSION", title: "Suspension & Fitments", badgeText: "Gas Absorbers", iconName: "build", order: 10 },
      { code: "INSURANCE", title: "Insurance Claims", badgeText: "Cashless Support", iconName: "shield", order: 11 },
      { code: "SOS_ROADSIDE", title: "Emergency SOS", badgeText: "24/7 Roadside", iconName: "emergency", order: 12 }
    ];
    await ServiceCategory.insertMany(categoriesData);
    console.log("Seeded 12 Service Categories.");

    // ==========================================
    // 5. SEED 16 BASIC & WORKSHOP SERVICE PACKAGES
    // ==========================================
    console.log("Seeding 16 Workshop Service Packages...");
    await Service.deleteMany({});
    const servicesData = [
      { name: "Basic Car Wash & Vacuum", description: "High-pressure snow foam exterior wash, tyre dressing, dashboard polish, and interior dry vacuuming.", price: 499, estimatedTime: 45 },
      { name: "Express Engine Oil & Filter Change", description: "Mineral/semi-synthetic engine oil replacement, OEM oil filter change, air filter blow-clean, and fluid top-up.", price: 1499, estimatedTime: 60 },
      { name: "Periodic Standard Service", description: "Synthetic engine oil & filter change, air & cabin filter cleaning, 40-point safety checkup, and coolant top-up.", price: 2499, estimatedTime: 120 },
      { name: "Comprehensive Major Service", description: "Full synthetic oil, spark plug inspection, throttle body clean, brake bleeding, AC filter clean, and wheel alignment.", price: 4999, estimatedTime: 240 },
      { name: "AC Gas Refill & Filter Cleaning", description: "Complete R134a refrigerant recharge, condenser coil pressure wash, and antibacterial AC vent spray.", price: 999, estimatedTime: 60 },
      { name: "Complete AC Cooling Coil & Compressor Care", description: "Cooling coil cleaning, compressor oil top-up, leak test with UV dye, and blower motor servicing.", price: 2199, estimatedTime: 150 },
      { name: "Computerized Wheel Alignment & Balancing", description: "3D 4-wheel laser alignment, computerized dynamic wheel balancing with adhesive/clip weights.", price: 799, estimatedTime: 45 },
      { name: "Tyre Rotation, Puncture & Nitrogen Refill", description: "All 4 tyre cross-rotation, valve stem check, tubeless puncture inspection, and pure Nitrogen inflation.", price: 399, estimatedTime: 30 },
      { name: "Front Brake Pad Replacement & Rotor Check", description: "Brake disc rotor inspection, caliper pin greasing, and OEM front disc pad set replacement.", price: 1299, estimatedTime: 60 },
      { name: "Battery Health Check & Terminal Service", description: "Load & alternator charging test, distilled water top-up, and anti-corrosion terminal coating.", price: 299, estimatedTime: 25 },
      { name: "50-Point Pre-Owned Car Inspection", description: "OBD-II computerized scan, engine compression, suspension test, paint thickness gauge, and road test.", price: 699, estimatedTime: 45 },
      { name: "Deep Interior Spa & Anti-Bacterial Sanitization", description: "Fabric seat shampooing, roof liner steam clean, leather conditioning, and ozone odor removal.", price: 1199, estimatedTime: 90 },
      { name: "Full Body Rubbing, Polishing & Waxing", description: "3-step machine compounding, minor scratch removal, swirl correction, and high-gloss carnauba wax.", price: 1599, estimatedTime: 120 },
      { name: "Headlight Restoration & Beam Alignment", description: "Yellowing oxidation wet-sanding, UV clear coat polish, and fog/headlight focus adjustment.", price: 599, estimatedTime: 45 },
      { name: "Clutch Plate & Release Bearing Overhaul", description: "Complete clutch set inspection/replacement, flywheel resurfacing, and gear oil top-up.", price: 5499, estimatedTime: 240 },
      { name: "3M Ceramic Coating (Paint Protection)", description: "Multi-stage paint correction, swirl mark removal, and 9H dual-layer hydrophobic ceramic shield.", price: 4999, estimatedTime: 360 }
    ];
    const insertedServices = await Service.insertMany(servicesData);
    console.log(`Seeded ${insertedServices.length} Workshop Services.`);

    // ==========================================
    // 6. SEED HERO PROMO BANNERS
    // ==========================================
    console.log("Seeding Hero Promo Banners...");
    await Banner.deleteMany({});
    const bannersData = [
      {
        title: "CHECK AND PAY CHALLAN ONLINE",
        subtitle: "100% Paperless & Instant Verification",
        actionUrl: "https://echallan.parivahan.gov.in/index/accused-challan",
        imageUrl: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?w=800&auto=format&fit=crop&q=80",
        tag: "PAY NOW >",
        order: 1
      },
      {
        title: "Monsoon Shield Package",
        subtitle: "40-Point Free Monsoon Checkup + Free Wiper Blades",
        actionUrl: "/monsoon",
        imageUrl: "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=800&auto=format&fit=crop&q=80",
        tag: "BOOK NOW >",
        order: 2
      },
      {
        title: "Summer AC Cooling Camp",
        subtitle: "Flat ₹999 AC Gas Recharge & Anti-Bacterial Clean",
        actionUrl: "/services",
        imageUrl: "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=800&auto=format&fit=crop&q=80",
        tag: "CLAIM >",
        order: 3
      }
    ];
    await Banner.insertMany(bannersData);
    console.log("Seeded 3 Hero Banners.");

    // ==========================================
    // 7. SEED FLEET VEHICLES (6 Vehicles across 3 Customers)
    // ==========================================
    console.log("Seeding Customer Fleet Vehicles...");
    await Vehicle.deleteMany({});

    const creta = await Vehicle.create({
      user: customer._id,
      brand: "Hyundai",
      model: "Creta",
      vehicleNumber: "GJ-01-AB-1234",
      fuelType: "DIESEL",
      transmission: "AUTOMATIC",
      manufacturingYear: 2022,
      kilometers: 28500
    });

    const swift = await Vehicle.create({
      user: customer._id,
      brand: "Maruti Suzuki",
      model: "Swift",
      vehicleNumber: "MH-02-CD-5678",
      fuelType: "PETROL",
      transmission: "MANUAL",
      manufacturingYear: 2021,
      kilometers: 34000
    });

    const nexon = await Vehicle.create({
      user: customer._id,
      brand: "Tata Motors",
      model: "Nexon EV",
      vehicleNumber: "DL-03-EF-9012",
      fuelType: "ELECTRIC",
      transmission: "AUTOMATIC",
      manufacturingYear: 2023,
      kilometers: 14200
    });

    const city = await Vehicle.create({
      user: customer2._id,
      brand: "Honda",
      model: "City",
      vehicleNumber: "GJ-05-KL-4321",
      fuelType: "PETROL",
      transmission: "AUTOMATIC",
      manufacturingYear: 2023,
      kilometers: 16800
    });

    const xuv700 = await Vehicle.create({
      user: customer2._id,
      brand: "Mahindra",
      model: "XUV700",
      vehicleNumber: "GJ-05-MN-7788",
      fuelType: "DIESEL",
      transmission: "AUTOMATIC",
      manufacturingYear: 2024,
      kilometers: 9400
    });

    const punch = await Vehicle.create({
      user: customer3._id,
      brand: "Tata Motors",
      model: "Punch",
      vehicleNumber: "GJ-06-PQ-2024",
      fuelType: "CNG",
      transmission: "MANUAL",
      manufacturingYear: 2024,
      kilometers: 6200
    });

    customer.activeVehicle = creta._id;
    await customer.save();
    customer2.activeVehicle = city._id;
    await customer2.save();
    customer3.activeVehicle = punch._id;
    await customer3.save();
    console.log("Seeded 6 Vehicles across 3 Customers.");

    // ==========================================
    // 8. SEED APPOINTMENTS (Completed, Active, Assigned, Pending)
    // ==========================================
    console.log("Seeding Appointments & Workshop Queue...");
    await Appointment.deleteMany({});

    const now = Date.now();
    const dayMs = 24 * 60 * 60 * 1000;

    const appt1 = await Appointment.create({
      customer: customer._id,
      vehicle: creta._id,
      service: insertedServices[2]._id, // Periodic Standard Service
      mechanic: mechanic._id,
      appointmentDate: new Date(now - 7 * dayMs),
      problemDescription: "Engine oil change & 40-point routine inspection",
      status: "COMPLETED",
      estimatedCost: 2499,
      finalCost: 2499,
      mechanicNotes: "Standard periodic service completed. Synthetic oil & oil filter replaced."
    });

    const appt2 = await Appointment.create({
      customer: customer._id,
      vehicle: swift._id,
      service: insertedServices[4]._id, // AC Gas Refill
      mechanic: mechanic._id,
      appointmentDate: new Date(now - 2 * dayMs),
      problemDescription: "AC cooling low in afternoon traffic",
      status: "COMPLETED",
      estimatedCost: 999,
      finalCost: 1149,
      mechanicNotes: "Refrigerant recharged and cabin filter replaced."
    });

    const appt3 = await Appointment.create({
      customer: customer._id,
      vehicle: nexon._id,
      service: insertedServices[0]._id, // Basic Car Wash & Vacuum
      mechanic: mechanic._id,
      appointmentDate: new Date(now + 1 * dayMs),
      problemDescription: "Weekend foam wash & interior vacuuming",
      status: "ASSIGNED",
      estimatedCost: 499,
      finalCost: 0,
      mechanicNotes: "Assigned to Bay 1 for tomorrow morning."
    });

    const appt4 = await Appointment.create({
      customer: customer._id,
      vehicle: creta._id,
      service: insertedServices[6]._id, // Wheel Alignment
      mechanic: mechanic._id,
      appointmentDate: new Date(now),
      problemDescription: "Car pulling slightly towards the left on highway",
      status: "IN_PROGRESS",
      estimatedCost: 799,
      finalCost: 0,
      mechanicNotes: "Vehicle mounted on 3D laser alignment bay."
    });

    const appt5 = await Appointment.create({
      customer: customer2._id,
      vehicle: city._id,
      service: insertedServices[8]._id, // Front Brake Pad Replacement
      mechanic: mechanic3._id,
      appointmentDate: new Date(now - 1 * dayMs),
      problemDescription: "Squeaking sound while braking at low speeds",
      status: "COMPLETED",
      estimatedCost: 1299,
      finalCost: 1450,
      mechanicNotes: "Front brake pads replaced and rotors skimmed."
    });

    const appt6 = await Appointment.create({
      customer: customer2._id,
      vehicle: xuv700._id,
      service: insertedServices[11]._id, // Deep Interior Spa
      mechanic: mechanic2._id,
      appointmentDate: new Date(now + 2 * dayMs),
      problemDescription: "Full interior spa before family road trip",
      status: "CONFIRMED",
      estimatedCost: 1199,
      finalCost: 0
    });

    const appt7 = await Appointment.create({
      customer: customer3._id,
      vehicle: punch._id,
      service: insertedServices[1]._id, // Express Engine Oil & Filter Change
      appointmentDate: new Date(now + 3 * dayMs),
      problemDescription: "First 6000 km express oil checkup",
      status: "PENDING",
      estimatedCost: 1499,
      finalCost: 0
    });

    console.log("Seeded 7 Appointments across all statuses (PENDING, CONFIRMED, ASSIGNED, IN_PROGRESS, COMPLETED).");

    // ==========================================
    // 9. SEED BILLS & PAYMENTS
    // ==========================================
    console.log("Seeding Bills & Invoices...");
    await Bill.deleteMany({});

    await Bill.create([
      {
        appointment: appt1._id,
        customer: customer._id,
        items: [
          { name: "Periodic Standard Service Package", quantity: 1, price: 2499, total: 2499 }
        ],
        subtotal: 2499,
        tax: 0,
        discount: 0,
        grandTotal: 2499,
        paymentStatus: "PAID",
        paymentMethod: "UPI"
      },
      {
        appointment: appt2._id,
        customer: customer._id,
        items: [
          { name: "AC Gas Refill & Filter Cleaning", quantity: 1, price: 999, total: 999 },
          { name: "OEM Cabin Air Filter", quantity: 1, price: 250, total: 250 }
        ],
        subtotal: 1249,
        tax: 50,
        discount: 150,
        grandTotal: 1149,
        paymentStatus: "PENDING",
        paymentMethod: "CASH"
      },
      {
        appointment: appt5._id,
        customer: customer2._id,
        items: [
          { name: "Front Brake Pad Set (Honda OEM)", quantity: 1, price: 1150, total: 1150 },
          { name: "Brake Servicing & Labor", quantity: 1, price: 300, total: 300 }
        ],
        subtotal: 1450,
        tax: 0,
        discount: 0,
        grandTotal: 1450,
        paymentStatus: "PAID",
        paymentMethod: "CARD"
      }
    ]);
    console.log("Seeded 3 Bills (2 PAID, 1 PENDING).");

    // ==========================================
    // 10. SEED WALLET TRANSACTIONS
    // ==========================================
    await WalletTransaction.deleteMany({});
    await WalletTransaction.create([
      {
        user: customer._id,
        amount: 1500,
        type: "CREDIT",
        description: "GarejX Miles Club Welcome Credits",
        referenceId: "WELCOME-1500"
      },
      {
        user: customer2._id,
        amount: 2200,
        type: "CREDIT",
        description: "GarejX Priority Referral & Welcome Bonus",
        referenceId: "WELCOME-2200"
      },
      {
        user: customer3._id,
        amount: 850,
        type: "CREDIT",
        description: "GarejX Signup Bonus",
        referenceId: "WELCOME-850"
      }
    ]);
    console.log("Seeded Wallet transactions.");

    // ==========================================
    // 11. SEED SOS ROADSIDE REQUESTS & PARTNER REQUESTS
    // ==========================================
    await SOSRequest.deleteMany({});
    await SOSRequest.create([
      {
        user: customer._id,
        phone: "+91 9876543210",
        latitude: 23.0225,
        longitude: 72.5714,
        locationName: "S.G. Highway near Iscon Cross Road, Ahmedabad",
        issueType: "FLAT_TYRE",
        notes: "Rear left tyre sidewall puncture",
        status: "RESOLVED"
      },
      {
        user: customer2._id,
        phone: "+91 9825011223",
        latitude: 21.1458,
        longitude: 72.7751,
        locationName: "VIP Road, Vesu, Surat",
        issueType: "BATTERY_JUMPSTART",
        notes: "Car not cranking after parking lights left on",
        status: "DISPATCHED"
      }
    ]);

    await PartnerRequest.deleteMany({});
    await PartnerRequest.create([
      {
        fullName: "Mahesh Desai",
        phone: "+91 9824055667",
        email: "mahesh.motors@example.com",
        workshopName: "Shreeji Auto Care & Multi-Brand Garage",
        city: "Rajkot",
        experienceYears: 8,
        servicesOffered: ["Periodic Service", "Denting & Painting", "AC Repair"],
        status: "PENDING"
      },
      {
        fullName: "Karan Mehta",
        phone: "+91 9909011224",
        email: "karan.detailing@example.com",
        workshopName: "Elite Car Spa & Wheel Hub",
        city: "Surat",
        experienceYears: 5,
        servicesOffered: ["Ceramic Coating", "Wheel Alignment", "Car Spa"],
        status: "APPROVED"
      }
    ]);
    console.log("Seeded SOS Requests and Partner Applications.");

    // ==========================================
    // 12. SEED GARAGE DETAILS
    // ==========================================
    await Garage.deleteMany({});
    await Garage.create({
      name: "GarejX Prime Workshop & Diagnostic Center",
      phone: "+91 9876543210",
      email: "contact@garejx.com",
      address: "Plot 42, Automotive Hub, S.G. Highway, Ahmedabad, Gujarat",
      openingTime: "08:30",
      closingTime: "20:00"
    });
    console.log("Seeded Garage workshop profile.");

    console.log("\n=============================================");
    console.log("SUCCESS: Master Indian Data Seeded to Atlas!");
    console.log("=============================================");
    console.log("Customer: customer@garejx.com / password@100");
    console.log("Mechanic: mechanic@garejx.com / password@100");
    console.log("Admin:    admin@garejx.com    / password@100");
    console.log("Users: 7 | Brands: 12 | Models: 34 | Categories: 12 | Services: 16 | Vehicles: 6 | Appointments: 7 | Bills: 3");
    process.exit(0);
  } catch (err) {
    console.error("FATAL SEED ERROR:", err);
    process.exit(1);
  }
}

seedIndianMasterData();
